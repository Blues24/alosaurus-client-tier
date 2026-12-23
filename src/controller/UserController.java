package controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URI;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import api.UserApiClient;
import api.UserApiClient.BidActionResult;
import api.UserApiClient.FlashSaleResult;
import api.WebSocketClientHandler;
import config.Modul34Config;
import model.BidEntry;
import model.Bidder;
import model.EscrowMutation;
import model.PageResult;
import model.PaginationMeta;
import model.UserLotItem;
import model.UserTransaction;
import service.FeeCalculationService;
import service.FeeCalculationService.FeeBreakdown;
import view.dialog.TopUpDialog;
import view.user.UserCatalogPanel;
import view.user.UserFrame;

public class UserController {
    private static final String WS_URI = Modul34Config.WS_URL;

    private final UserFrame frame;
    private final UserApiClient apiClient = new UserApiClient();
    private Bidder activeBidder;
    private final Runnable onLogout;

    private int catalogPage = 1;
    private int catalogTotalPages = 1;
    private String searchKeyword = "";
    private String jalurFilter = "ALL";
    private final Timer searchTimer;
    private WebSocketClientHandler wsClient;
    private SwingWorker<PageResult<UserLotItem>, Void> activeCatalogWorker;

    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public UserController(UserFrame frame, Bidder initialBidder, Runnable onLogout) {
        this.frame = frame;
        this.activeBidder = initialBidder;
        this.onLogout = onLogout;

        this.searchTimer = new Timer(300, e -> {
            catalogPage = 1;
            loadCatalog();
        });
        this.searchTimer.setRepeats(false);

        frame.updateBidderInfo(activeBidder);
        setupListeners();
        setupWebSocket();
        initialLoad();
    }

    private void setupListeners() {
        MapNav(UserFrame.CARD_CATALOG, () -> {
            frame.showCard(UserFrame.CARD_CATALOG);
            frame.getCatalogPanel().selectJalur("ALL");
        });
        MapNav(UserFrame.CARD_AUCTION_ROOM, () -> {
            frame.showCard(UserFrame.CARD_AUCTION_ROOM);
            if (frame.getLiveAuctionRoomPanel().getActiveAuctionLot() == null) {
                loadDefaultAuctionLot();
            } else {
                refreshActiveLotBids();
            }
        });
        MapNav(UserFrame.CARD_FLASH_SALE, () -> {
            frame.showCard(UserFrame.CARD_FLASH_SALE);
            frame.getCatalogPanel().selectJalur("Direct Flash Sale");
        });
        MapNav(UserFrame.CARD_MUTASI, () -> {
            frame.showCard(UserFrame.CARD_MUTASI);
            loadMutasi();
        });
        MapNav(UserFrame.CARD_TRANSAKSI, () -> {
            frame.showCard(UserFrame.CARD_TRANSAKSI);
            loadTransaksi();
        });

        UserCatalogPanel cat = frame.getCatalogPanel();
        cat.setCallbacks(
                this::enterAuctionRoom,
                this::buyFlashSaleItem,
                jalur -> {
                    this.jalurFilter = jalur;
                    this.catalogPage = 1;
                    loadCatalog();
                }
        );

        cat.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onSearchChanged(); }
            private void onSearchChanged() {
                searchKeyword = cat.getSearchField().getText().trim();
                searchTimer.restart();
            }
        });

        cat.getPrevPageBtn().addActionListener(e -> {
            if (catalogPage > 1) {
                catalogPage--;
                loadCatalog();
            }
        });
        cat.getNextPageBtn().addActionListener(e -> {
            if (catalogPage < catalogTotalPages) {
                catalogPage++;
                loadCatalog();
            }
        });

        frame.getLiveAuctionRoomPanel().setCallbacks(this::submitBid, this::buyFlashSaleItem);
        frame.getTopUpButton().addActionListener(e -> openTopUpDialog());
        frame.getMutasiPanel().getRefreshButton().addActionListener(e -> loadMutasi());
        frame.getTransaksiPanel().getRefreshButton().addActionListener(e -> loadTransaksi());

        frame.getLogoutButton().addActionListener(e -> {
            shutdownWs();
            if (onLogout != null) onLogout.run();
        });

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdownWs();
            }
        });
    }

    private void MapNav(String cardKey, Runnable action) {
        JButton btn = frame.getNavButtons().get(cardKey);
        if (btn != null) {
            btn.addActionListener(e -> action.run());
        }
    }

    private void initialLoad() {
        refreshProfile();
        loadCatalog();
        loadDefaultAuctionLot();
        loadFeaturedFlashSale();
        frame.getLiveAuctionRoomPanel().pushActivityTicker("SYSTEM", "Terhubung sebagai Bidder: " + activeBidder.getNamaBidder());
    }

    private void refreshProfile() {
        new SwingWorker<Bidder, Void>() {
            @Override protected Bidder doInBackground() throws Exception {
                return apiClient.getProfile(activeBidder.getIdBidder());
            }
            @Override protected void done() {
                try {
                    Bidder profile = get();
                    if (profile != null) {
                        activeBidder = profile;
                        frame.updateBidderInfo(activeBidder);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void loadCatalog() {
        if (activeCatalogWorker != null && !activeCatalogWorker.isDone()) {
            activeCatalogWorker.cancel(true);
        }
        frame.getProgressBar().setIndeterminate(true);
        frame.getProgressBar().setString("Memuat katalog lot...");
        activeCatalogWorker = new SwingWorker<PageResult<UserLotItem>, Void>() {
            @Override protected PageResult<UserLotItem> doInBackground() throws Exception {
                return apiClient.findCatalog(searchKeyword, jalurFilter, catalogPage, 24);
            }
            @Override protected void done() {
                if (isCancelled()) return;
                frame.getProgressBar().setIndeterminate(false);
                try {
                    PageResult<UserLotItem> res = get();
                    frame.getCatalogPanel().renderCatalog(res.getItems());
                    PaginationMeta meta = res.getPagination();
                    if (meta != null) {
                        catalogTotalPages = Math.max(1, meta.getTotalPages());
                        frame.getCatalogPanel().getPageInfoLabel().setText("Halaman " + meta.getPage() + " / " + catalogTotalPages);
                        frame.getCatalogPanel().getTotalLabel().setText(meta.getTotalRecords() + " Item Aktif");
                        frame.getCatalogPanel().getPrevPageBtn().setEnabled(meta.getPage() > 1);
                        frame.getCatalogPanel().getNextPageBtn().setEnabled(meta.getPage() < catalogTotalPages);
                    }
                    frame.getProgressBar().setString("Katalog siap");
                } catch (CancellationException ignored) {
                } catch (Exception ex) {
                    frame.getProgressBar().setString("Gagal memuat katalog");
                }
            }
        };
        activeCatalogWorker.execute();
    }

    private void loadDefaultAuctionLot() {
        new SwingWorker<PageResult<UserLotItem>, Void>() {
            @Override protected PageResult<UserLotItem> doInBackground() throws Exception {
                return apiClient.findCatalog("", "Live Auction", 1, 1);
            }
            @Override protected void done() {
                try {
                    PageResult<UserLotItem> res = get();
                    if (res.getItems() != null && !res.getItems().isEmpty()) {
                        UserLotItem first = res.getItems().get(0);
                        loadBidHistoryForLot(first);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void loadFeaturedFlashSale() {
        new SwingWorker<PageResult<UserLotItem>, Void>() {
            @Override protected PageResult<UserLotItem> doInBackground() throws Exception {
                return apiClient.findCatalog("", "Direct Flash Sale", 1, 1);
            }
            @Override protected void done() {
                try {
                    PageResult<UserLotItem> res = get();
                    UserLotItem item = (res.getItems() != null && !res.getItems().isEmpty()) ? res.getItems().get(0) : null;
                    frame.getLiveAuctionRoomPanel().setFeaturedFlashSale(item);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void enterAuctionRoom(UserLotItem lot) {
        frame.showCard(UserFrame.CARD_AUCTION_ROOM);
        loadBidHistoryForLot(lot);
    }

    private void loadBidHistoryForLot(UserLotItem lot) {
        new SwingWorker<List<BidEntry>, Void>() {
            @Override protected List<BidEntry> doInBackground() throws Exception {
                return apiClient.getBidHistory(lot.getIdKurasiLot());
            }
            @Override protected void done() {
                try {
                    frame.getLiveAuctionRoomPanel().setActiveAuctionLot(lot, get());
                } catch (Exception ignored) {
                    frame.getLiveAuctionRoomPanel().setActiveAuctionLot(lot, List.of());
                }
            }
        }.execute();
    }

    private void refreshActiveLotBids() {
        UserLotItem active = frame.getLiveAuctionRoomPanel().getActiveAuctionLot();
        if (active == null) return;
        new SwingWorker<List<BidEntry>, Void>() {
            @Override protected List<BidEntry> doInBackground() throws Exception {
                return apiClient.getBidHistory(active.getIdKurasiLot());
            }
            @Override protected void done() {
                try {
                    List<BidEntry> bids = get();
                    long topPrice = bids.isEmpty() ? active.getHargaSaatIni() : bids.get(0).getNominalBid();
                    String winner = bids.isEmpty() ? active.getPemenangSementara() : bids.get(0).getNamaBidder();
                    frame.getLiveAuctionRoomPanel().updateBidFeed(topPrice, winner, bids);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void submitBid(long nominal) {
        UserLotItem lot = frame.getLiveAuctionRoomPanel().getActiveAuctionLot();
        if (lot == null) {
            JOptionPane.showMessageDialog(frame, "Pilih lot Live Auction terlebih dahulu.");
            return;
        }
        frame.getProgressBar().setIndeterminate(true);
        frame.getProgressBar().setString("Mengirim penawaran bid...");
        new SwingWorker<BidActionResult, Void>() {
            @Override protected BidActionResult doInBackground() throws Exception {
                return apiClient.placeBid(lot.getIdKurasiLot(), activeBidder.getIdBidder(), nominal);
            }
            @Override protected void done() {
                frame.getProgressBar().setIndeterminate(false);
                try {
                    BidActionResult res = get();
                    if (res != null && res.bidder != null) {
                        activeBidder = res.bidder;
                        frame.updateBidderInfo(activeBidder);
                    }
                    if (res != null) {
                        frame.getLiveAuctionRoomPanel().updateBidFeed(res.harga_saat_ini, res.pemenang_sementara, res.bids);
                    }
                    frame.getProgressBar().setString("Bid terkirim");
                } catch (Exception ex) {
                    frame.getProgressBar().setString("Bid ditolak");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(frame, msg, "Bid Gagal", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void buyFlashSaleItem(UserLotItem item) {
        long harga = item.getHargaDasar();
        // shortcut: tarif PPN 12% masih mengikuti angka lama, ganti dari API pengaturan bila backend menyediakan.
        FeeBreakdown fees = FeeCalculationService.computeFees(
                harga, Modul34Config.DEFAULT_PLATFORM_FEE_PCT,
                FeeCalculationService.DASAR_HARGA_TERBENTUK, 12.0, 0L);
        long biayaDanPajak = fees.biayaAplikasi + fees.nominalPajak;
        long total = harga + biayaDanPajak;

        int confirm = JOptionPane.showConfirmDialog(frame,
                "Beli langsung " + item.getNamaItem() + "?\n"
                        + "Harga Item: " + rupiahFormat.format(harga) + "\n"
                        + "Biaya Aplikasi (5%) + PPN (12%): " + rupiahFormat.format(biayaDanPajak) + "\n"
                        + "Total Potong Saldo: " + rupiahFormat.format(total),
                "Konfirmasi Pembelian Flash Sale", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        frame.getProgressBar().setIndeterminate(true);
        frame.getProgressBar().setString("Memproses pembelian Flash Sale...");
        new SwingWorker<FlashSaleResult, Void>() {
            @Override protected FlashSaleResult doInBackground() throws Exception {
                return apiClient.buyFlashSale(item.getIdKurasiLot(), activeBidder.getIdBidder(), 1);
            }
            @Override protected void done() {
                frame.getProgressBar().setIndeterminate(false);
                try {
                    FlashSaleResult res = get();
                    if (res != null && res.bidder != null) {
                        activeBidder = res.bidder;
                        frame.updateBidderInfo(activeBidder);
                    }
                    loadCatalog();
                    loadFeaturedFlashSale();
                    String kode = res != null ? res.kode_transaksi : "-";
                    int stok = res != null ? res.stok_tersisa : 0;
                    frame.getProgressBar().setString("Transaksi berhasil: " + kode);
                    JOptionPane.showMessageDialog(frame,
                            "Pembelian berhasil!\nKode Transaksi: " + kode
                                    + "\nStok tersisa: " + stok,
                            "Sukses", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    frame.getProgressBar().setString("Pembelian gagal");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(frame, msg, "Gagal", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void openTopUpDialog() {
        TopUpDialog dlg = new TopUpDialog(frame);
        dlg.setVisible(true);
        Long nominal = dlg.getConfirmedNominal();
        if (nominal == null) return;

        frame.getProgressBar().setIndeterminate(true);
        frame.getProgressBar().setString("Memproses Top-Up...");
        new SwingWorker<Bidder, Void>() {
            @Override protected Bidder doInBackground() throws Exception {
                return apiClient.topUp(activeBidder.getIdBidder(), nominal, dlg.getConfirmedMetode());
            }
            @Override protected void done() {
                frame.getProgressBar().setIndeterminate(false);
                try {
                    Bidder updated = get();
                    if (updated != null) {
                        activeBidder = updated;
                        frame.updateBidderInfo(activeBidder);
                    }
                    loadMutasi();
                    frame.getProgressBar().setString("Top-Up berhasil");
                    JOptionPane.showMessageDialog(frame,
                            "Saldo tersedia bertambah " + rupiahFormat.format(nominal),
                            "Top-Up Sukses", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, "Top-Up gagal: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void loadMutasi() {
        new SwingWorker<List<EscrowMutation>, Void>() {
            @Override protected List<EscrowMutation> doInBackground() throws Exception {
                return apiClient.getMutasi(activeBidder.getIdBidder());
            }
            @Override protected void done() {
                try { frame.getMutasiPanel().setMutations(get()); } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void loadTransaksi() {
        new SwingWorker<List<UserTransaction>, Void>() {
            @Override protected List<UserTransaction> doInBackground() throws Exception {
                return apiClient.getTransaksi(activeBidder.getIdBidder());
            }
            @Override protected void done() {
                try { frame.getTransaksiPanel().setTransactions(get()); } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void setupWebSocket() {
        try {
            wsClient = new WebSocketClientHandler(
                    new URI(WS_URI),
                    this::handleWsMessage,
                    connected -> SwingUtilities.invokeLater(() -> frame.setWebSocketConnected(connected))
            );
            wsClient.connect();
        } catch (Exception e) {
            frame.setWebSocketConnected(false);
        }
    }

    private void handleWsMessage(String raw) {
        SwingUtilities.invokeLater(() -> {
            try {
                JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
                String event = obj.has("event") ? obj.get("event").getAsString() : "EVENT";
                JsonObject data = obj.has("data") && obj.get("data").isJsonObject()
                        ? obj.getAsJsonObject("data") : new JsonObject();

                switch (event) {
                    case "BID_MASUK" -> {
                        String bName = data.has("bidder") ? data.get("bidder").getAsString() : "Bidder";
                        long nom = data.has("nominal") ? data.get("nominal").getAsLong() : 0;
                        long lotId = data.has("id_lot") ? data.get("id_lot").getAsLong() : 0;
                        String item = data.has("nama_item") ? data.get("nama_item").getAsString() : "";
                        frame.getLiveAuctionRoomPanel().pushActivityTicker("BID_MASUK",
                                bName + " menawar " + rupiahFormat.format(nom) + " pada Lot #" + lotId + " (" + item + ")");
                        UserLotItem active = frame.getLiveAuctionRoomPanel().getActiveAuctionLot();
                        if (active != null && (lotId <= 0 || lotId == active.getIdKurasiLot())) {
                            refreshActiveLotBids();
                        }
                        refreshProfile();
                        loadCatalog();
                    }
                    case "STOK_UPDATE" -> {
                        String item = data.has("nama_item") ? data.get("nama_item").getAsString() : "Item";
                        int stok = data.has("stok_tersisa") ? data.get("stok_tersisa").getAsInt() : 0;
                        frame.getLiveAuctionRoomPanel().pushActivityTicker("STOK_UPDATE",
                                item + " tersisa " + stok + " unit");
                        loadCatalog();
                        loadFeaturedFlashSale();
                    }
                    case "SALDO_UPDATE" -> {
                        refreshProfile();
                    }
                    case "item_updated", "lot_status_changed" -> {
                        frame.getLiveAuctionRoomPanel().pushActivityTicker(event.toUpperCase(),
                                "Katalog / kurasi lot diperbarui oleh Admin");
                        loadCatalog();
                        loadFeaturedFlashSale();
                    }
                }
            } catch (Exception ignored) {}
        });
    }

    private void shutdownWs() {
        searchTimer.stop();
        if (activeCatalogWorker != null && !activeCatalogWorker.isDone()) {
            activeCatalogWorker.cancel(true);
        }
        frame.getLiveAuctionRoomPanel().stopTimer();
        if (wsClient != null) {
            wsClient.shutdown();
        }
    }
}
