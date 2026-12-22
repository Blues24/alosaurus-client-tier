package controller;

import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import api.Modul34ApiClient;
import api.Modul34ApiClient.ApiException;
import api.Modul34ApiClient.PagedList;
import api.Modul34TransaksiApi;
import config.Modul34Config;
import model.Bidder;
import model.JenisPajak;
import model.MetodePembayaran;
import model.SesiLelang;
import model.TransaksiEscrow;
import service.AuthSessionService;
import service.FeeCalculationService;
import util.RupiahFormatter;
import view.TransaksiPajakPanel;
import worker.BidderSesiWorker;
import worker.TransaksiEscrowWorker;

/**
 * Controller Modul 4: mengorkestrasi Pajak, Metode Pembayaran, Kalkulator Fee/Pajak,
 * Settlement Sesi (idempotent, operator/admin only), dan Riwayat Escrow (500k rows paginated).
 * Logika domain kalkulasi didelegasikan ke {@link FeeCalculationService} dan state sesi ke {@link AuthSessionService}.
 */
public class TransaksiPajakController {
    private final TransaksiPajakPanel panel;
    private final AuthSessionService sessionService;
    private final Modul34TransaksiApi transaksiApi;

    private int escrowPage = 1;
    private int escrowLimit = Modul34Config.DEFAULT_PAGE_SIZE;
    private int escrowTotalPages = 1;
    private String lastEscrowQueryKey = "";
    private TransaksiEscrowWorker<?> activeEscrowWorker;

    private Runnable onSettledSuccess;
    private Runnable onUnauthorized;

    /** Hasil kalkulasi biaya & pajak menggunakan aritmetika long murni. */
    public static final class FeeBreakdown {
        public final long hargaTerbentuk;
        public final long biayaAplikasi;
        public final String dasarPengenaan;
        public final long objekPajak;
        public final long nominalPajak;
        public final long biayaLayananTetap;
        public final long totalBayarBidder;
        public final long danaBersihSeller;

        public FeeBreakdown(long hargaTerbentuk, long biayaAplikasi, String dasarPengenaan,
                            long objekPajak, long nominalPajak, long biayaLayananTetap,
                            long totalBayarBidder, long danaBersihSeller) {
            this.hargaTerbentuk = hargaTerbentuk;
            this.biayaAplikasi = biayaAplikasi;
            this.dasarPengenaan = dasarPengenaan;
            this.objekPajak = objekPajak;
            this.nominalPajak = nominalPajak;
            this.biayaLayananTetap = biayaLayananTetap;
            this.totalBayarBidder = totalBayarBidder;
            this.danaBersihSeller = danaBersihSeller;
        }
    }

    public TransaksiPajakController(TransaksiPajakPanel panel, Modul34ApiClient apiClient) {
        this(panel, apiClient.getSessionService(), apiClient);
    }

    /** Konstruktor DIP/ISP: memungkinkan injeksi mock/fake untuk pengujian terisolasi. */
    public TransaksiPajakController(TransaksiPajakPanel panel,
                                    AuthSessionService sessionService,
                                    Modul34TransaksiApi transaksiApi) {
        this.panel = panel;
        this.sessionService = sessionService;
        this.transaksiApi = transaksiApi;

        BidderSesiWorker.registerUnauthorizedHandler(panel, this::handleUnauthorizedSession);
        wireEvents();
        setActiveBidder(sessionService.getActiveBidder());
        recalculatePreviewQuietly();
    }

    public void setOnSettledSuccess(Runnable callback) {
        this.onSettledSuccess = callback;
    }

    public void setOnUnauthorized(Runnable callback) {
        this.onUnauthorized = callback;
    }

    /** Membatalkan worker aktif & melepas handler 401 saat panel/frame ditutup. */
    public void shutdown() {
        BidderSesiWorker.registerUnauthorizedHandler(panel, null);
        if (activeEscrowWorker != null) {
            activeEscrowWorker.cancel(true);
        }
    }

    private void handleUnauthorizedSession() {
        sessionService.clearSession();
        setActiveBidder(null);
        if (onUnauthorized != null) {
            onUnauthorized.run();
        }
    }

    /**
     * Delegasi backwards-compatible ke {@link FeeCalculationService#computeFees}.
     */
    public static FeeBreakdown computeFees(long hargaTerbentuk, double platformFeePct,
                                           String dasarPengenaan, double persentaseTarif,
                                           long biayaLayananTetap) {
        FeeCalculationService.FeeBreakdown fb = FeeCalculationService.computeFees(
                hargaTerbentuk, platformFeePct, dasarPengenaan, persentaseTarif, biayaLayananTetap);
        return new FeeBreakdown(fb.hargaTerbentuk, fb.biayaAplikasi, fb.dasarPengenaan,
                fb.objekPajak, fb.nominalPajak, fb.biayaLayananTetap,
                fb.totalBayarBidder, fb.danaBersihSeller);
    }

    public void setActiveBidder(Bidder bidder) {
        boolean isOpOrAdmin = bidder != null && bidder.isOperatorOrAdmin();
        panel.setOperatorControlsEnabled(isOpOrAdmin);
        if (bidder != null) {
            panel.updateRoleBadgeText(bidder.getRole(), isOpOrAdmin);
        } else {
            panel.updateRoleBadgeText(null, false);
        }
    }

    /** Dipanggil saat pengguna menekan "Finalisasi / Settle" dari SesiLelangPanel. */
    public void prepareSettlementFromSession(SesiLelang sesi) {
        if (sesi == null) return;
        panel.getSettleSesiIdField().setText(String.valueOf(sesi.getId()));
        long harga = sesi.getHargaSaatIni() > 0 ? sesi.getHargaSaatIni() : sesi.getHargaAwal();
        panel.getHargaTerbentukField().setText(String.valueOf(harga));
        panel.switchSubTab(TransaksiPajakPanel.TAB_CHECKOUT);
        recalculatePreview();
    }

    /** Hook sinkronisasi event WS auction.settled. */
    public void onAuctionSettledEvent(long sesiId, Long transaksiId, Long totalBayar) {
        if (sesiId <= 0) return;
        StringBuilder sb = new StringBuilder("Sesi #").append(sesiId).append(" telah difinalisasi (Selesai)");
        if (transaksiId != null && transaksiId > 0) {
            sb.append(" • Transaksi Escrow #").append(transaksiId);
            panel.getLookupEscrowIdField().setText(String.valueOf(transaksiId));
        }
        if (totalBayar != null && totalBayar > 0) {
            sb.append(" • Total: ").append(RupiahFormatter.format(totalBayar));
        }
        panel.showSettlementBanner(sb.toString());
        if (transaksiId != null && transaksiId > 0 && sessionService.isOperatorOrAdmin()) {
            inspectEscrowById(transaksiId);
        }
    }

    public void loadAll() {
        loadJenisPajak();
        loadMetodePembayaran();
        loadEscrowPage();
    }

    private void wireEvents() {
        panel.getPrimaryHeaderBtn().addActionListener(e -> {
            switch (panel.getActiveTab()) {
                case TransaksiPajakPanel.TAB_ESCROW -> loadEscrowPage();
                case TransaksiPajakPanel.TAB_MASTER -> {
                    loadJenisPajak();
                    loadMetodePembayaran();
                }
                default -> {
                    recalculatePreview();
                    loadJenisPajak();
                    loadMetodePembayaran();
                }
            }
        });

        DocumentListener recalcListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { recalculatePreviewQuietly(); }
            @Override public void removeUpdate(DocumentEvent e) { recalculatePreviewQuietly(); }
            @Override public void changedUpdate(DocumentEvent e) { recalculatePreviewQuietly(); }
        };
        panel.getHargaTerbentukField().getDocument().addDocumentListener(recalcListener);
        panel.getPlatformFeePctField().getDocument().addDocumentListener(recalcListener);
        panel.getPajakCombo().addActionListener(e -> recalculatePreviewQuietly());
        panel.getMetodeCombo().addActionListener(e -> recalculatePreviewQuietly());
        panel.getCalcPreviewBtn().addActionListener(e -> recalculatePreview());

        panel.getSettleBtn().addActionListener(e -> settleAuctionFlow());
        panel.getLookupEscrowBtn().addActionListener(e -> inspectEscrowFromField());
        panel.getLookupEscrowIdField().addActionListener(e -> inspectEscrowFromField());

        panel.getEscrowSearchBtn().addActionListener(e -> { escrowPage = 1; loadEscrowPage(); });
        panel.getEscrowSearchField().addActionListener(e -> { escrowPage = 1; loadEscrowPage(); });
        panel.getEscrowStatusFilter().addActionListener(e -> { escrowPage = 1; loadEscrowPage(); });
        panel.getEscrowRefreshBtn().addActionListener(e -> loadEscrowPage());
        panel.getEscrowInspectRowBtn().addActionListener(e -> inspectSelectedEscrowRow());
        panel.getEscrowFirstBtn().addActionListener(e -> { escrowPage = 1; loadEscrowPage(); });
        panel.getEscrowPrevBtn().addActionListener(e -> {
            resetEscrowPageIfQueryChanged();
            if (escrowPage > 1) escrowPage--;
            loadEscrowPage();
        });
        panel.getEscrowNextBtn().addActionListener(e -> {
            if (!resetEscrowPageIfQueryChanged() && escrowPage < escrowTotalPages) escrowPage++;
            loadEscrowPage();
        });
        panel.getEscrowLastBtn().addActionListener(e -> {
            if (!resetEscrowPageIfQueryChanged()) escrowPage = escrowTotalPages;
            loadEscrowPage();
        });
        panel.getEscrowPageSizeCombo().addActionListener(e -> {
            Integer selected = (Integer) panel.getEscrowPageSizeCombo().getSelectedItem();
            if (selected != null && selected != escrowLimit) {
                escrowLimit = selected;
                escrowPage = 1;
                loadEscrowPage();
            }
        });

        panel.getRefreshPajakBtn().addActionListener(e -> loadJenisPajak());
        panel.getAddPajakBtn().addActionListener(e -> addPajakFlow());
        panel.getEditPajakBtn().addActionListener(e -> editPajakFlow());
        panel.getDeletePajakBtn().addActionListener(e -> deletePajakFlow());

        panel.getRefreshMetodeBtn().addActionListener(e -> loadMetodePembayaran());
        panel.getAddMetodeBtn().addActionListener(e -> addMetodeFlow());
        panel.getEditMetodeBtn().addActionListener(e -> editMetodeFlow());
        panel.getDeleteMetodeBtn().addActionListener(e -> deleteMetodeFlow());
    }

    private String currentEscrowQueryKey() {
        return panel.getEscrowSearchField().getText().trim() + "|"
                + panel.getEscrowStatusFilter().getSelectedItem();
    }

    private boolean resetEscrowPageIfQueryChanged() {
        String now = currentEscrowQueryKey();
        if (!now.equals(lastEscrowQueryKey)) {
            escrowPage = 1;
            return true;
        }
        return false;
    }

    private void recalculatePreviewQuietly() {
        try {
            long harga = RupiahFormatter.parseStrict(panel.getHargaTerbentukField().getText());
            double pct = parsePlatformFeePct();
            if (harga < 0 || pct < 0.0 || pct > 1.0) {
                return;
            }
            JenisPajak jp = (JenisPajak) panel.getPajakCombo().getSelectedItem();
            MetodePembayaran mp = (MetodePembayaran) panel.getMetodeCombo().getSelectedItem();

            FeeBreakdown fb = computeFees(
                    harga,
                    pct,
                    jp != null ? jp.getDasarPengenaan() : "harga_terbentuk",
                    jp != null ? jp.getPersentaseTarif() : 0.0,
                    mp != null ? mp.getBiayaLayananTetap() : 0L);

            panel.showFeePreview(fb.hargaTerbentuk, fb.biayaAplikasi, fb.dasarPengenaan,
                    fb.objekPajak, fb.nominalPajak, fb.biayaLayananTetap,
                    fb.totalBayarBidder, fb.danaBersihSeller);
        } catch (IllegalArgumentException | ArithmeticException ignored) {
            // Biarkan nilai valid terakhir tampil selama pengguna masih mengetik.
        }
    }

    public void recalculatePreview() {
        try {
            long harga = RupiahFormatter.parseStrict(panel.getHargaTerbentukField().getText());
            double pct = parsePlatformFeePct();
            JenisPajak jp = (JenisPajak) panel.getPajakCombo().getSelectedItem();
            MetodePembayaran mp = (MetodePembayaran) panel.getMetodeCombo().getSelectedItem();

            FeeBreakdown fb = computeFees(
                    harga,
                    pct,
                    jp != null ? jp.getDasarPengenaan() : "harga_terbentuk",
                    jp != null ? jp.getPersentaseTarif() : 0.0,
                    mp != null ? mp.getBiayaLayananTetap() : 0L);

            panel.showFeePreview(fb.hargaTerbentuk, fb.biayaAplikasi, fb.dasarPengenaan,
                    fb.objekPajak, fb.nominalPajak, fb.biayaLayananTetap,
                    fb.totalBayarBidder, fb.danaBersihSeller);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Harga terbentuk harus berupa bilangan bulat IDR valid dan platform fee berupa angka.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            JOptionPane.showMessageDialog(panel,
                    ex.getMessage(),
                    "Validasi Nominal / Overflow", JOptionPane.WARNING_MESSAGE);
        }
    }

    private double parsePlatformFeePct() {
        String raw = panel.getPlatformFeePctField().getText().trim().replace(",", ".");
        if (raw.isEmpty()) return Modul34Config.DEFAULT_PLATFORM_FEE_PCT;
        return Double.parseDouble(raw) / 100.0;
    }

    private boolean requireOperatorRole() {
        if (!sessionService.isOperatorOrAdmin()) {
            JOptionPane.showMessageDialog(panel,
                    "Akses ditolak. Fitur ini hanya tersedia untuk akun dengan role operator atau admin.",
                    "Akses Ditolak (403)", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    private void settleAuctionFlow() {
        if (!requireOperatorRole()) return;

        String rawId = panel.getSettleSesiIdField().getText().trim();
        long sesiId;
        try {
            sesiId = Long.parseLong(rawId);
            if (sesiId <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Masukkan ID Sesi Lelang yang valid (bilangan bulat positif).",
                    "Validasi Sesi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(panel,
                "Finalisasi Sesi Lelang #" + sesiId + " menjadi Transaksi Escrow?\n"
                        + "Operasi ini bersifat idempotent di server Go.",
                "Konfirmasi Settlement", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        JenisPajak jp = (JenisPajak) panel.getPajakCombo().getSelectedItem();
        MetodePembayaran mp = (MetodePembayaran) panel.getMetodeCombo().getSelectedItem();
        String catatan = panel.getCatatanField().getText();

        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel,
                panel.getProgressBar(),
                "Memfinalisasi sesi #" + sesiId + "...",
                "Sesi #" + sesiId + " selesai",
                () -> Modul34ApiClient.await(transaksiApi.settleAuctionAsync(
                        sesiId,
                        mp != null ? mp.getId() : null,
                        jp != null ? jp.getId() : null,
                        catatan)),
                tx -> {
                    panel.showEscrowDetail(tx);
                    if (tx != null && tx.getId() > 0) {
                        panel.getLookupEscrowIdField().setText(String.valueOf(tx.getId()));
                    }
                    panel.showSettlementBanner("Sesi #" + sesiId + " berhasil difinalisasi • "
                            + (tx != null && tx.getKodeTransaksi() != null ? tx.getKodeTransaksi() : "Escrow tersimpan"));
                    if (onSettledSuccess != null) {
                        onSettledSuccess.run();
                    }
                },
                null,
                () -> panel.setMutationBusy(false));
    }

    private void inspectEscrowFromField() {
        if (!requireOperatorRole()) return;
        String raw = panel.getLookupEscrowIdField().getText().trim();
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) throw new NumberFormatException();
            inspectEscrowById(id);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel,
                    "Masukkan ID Transaksi Escrow berupa bilangan bulat positif.",
                    "Validasi ID", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void inspectSelectedEscrowRow() {
        if (!requireOperatorRole()) return;
        TransaksiEscrow row = panel.getSelectedEscrow();
        if (row == null) {
            JOptionPane.showMessageDialog(panel,
                    "Pilih satu baris transaksi escrow terlebih dahulu.",
                    "Pilih Transaksi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        panel.getLookupEscrowIdField().setText(String.valueOf(row.getId()));
        panel.showEscrowDetail(row);
        panel.switchSubTab(TransaksiPajakPanel.TAB_CHECKOUT);
        inspectEscrowById(row.getId());
    }

    public void inspectEscrowById(long escrowId) {
        if (!requireOperatorRole()) return;
        TransaksiEscrowWorker.run(
                panel,
                panel.getProgressBar(),
                "Mengambil escrow #" + escrowId + "...",
                "Escrow #" + escrowId + " termuat",
                () -> Modul34ApiClient.await(transaksiApi.getEscrowByIdAsync(escrowId)),
                panel::showEscrowDetail);
    }

    // -------------------------------------------------------------------------
    // Paginated Escrow History (500k rows)
    // -------------------------------------------------------------------------

    public void loadEscrowPage() {
        if (activeEscrowWorker != null && !activeEscrowWorker.isDone()) {
            activeEscrowWorker.cancel(true);
        }
        resetEscrowPageIfQueryChanged();
        String search = panel.getEscrowSearchField().getText();
        String status = (String) panel.getEscrowStatusFilter().getSelectedItem();
        lastEscrowQueryKey = currentEscrowQueryKey();
        int reqPage = escrowPage;
        int reqLimit = escrowLimit;

        activeEscrowWorker = TransaksiEscrowWorker.run(
                panel,
                panel.getProgressBar(),
                "Memuat riwayat escrow (hal " + reqPage + ")...",
                "Riwayat escrow siap",
                () -> Modul34ApiClient.await(transaksiApi.listEscrowAsync(reqPage, reqLimit, search, status)),
                (PagedList<TransaksiEscrow> paged) -> {
                    escrowTotalPages = paged.totalPages;
                    panel.setEscrowPage(paged.items, paged.totalRecords, paged.page, paged.totalPages);
                },
                err -> {
                    if (err instanceof ApiException apiEx && apiEx.getStatusCode() == 404) {
                        panel.setEscrowPage(List.of(), 0, 1, 1);
                        return;
                    }
                    BidderSesiWorker.showIndonesianErrorDialog(panel, err);
                });
    }

    // -------------------------------------------------------------------------
    // Master Jenis Pajak & Metode Pembayaran CRUD
    // -------------------------------------------------------------------------

    public void loadJenisPajak() {
        TransaksiEscrowWorker.run(
                panel,
                panel.getProgressBar(),
                "Memuat jenis pajak...",
                "Jenis pajak siap",
                () -> Modul34ApiClient.await(transaksiApi.listJenisPajakAsync()),
                list -> {
                    panel.setPajakList(list);
                    recalculatePreviewQuietly();
                },
                err -> {
                    if (err instanceof ApiException apiEx && apiEx.getStatusCode() == 404) {
                        panel.setPajakList(List.of());
                        return;
                    }
                    BidderSesiWorker.showIndonesianErrorDialog(panel, err);
                });
    }

    private void addPajakFlow() {
        if (!requireOperatorRole()) return;
        JenisPajak jp = panel.showPajakFormDialog(null);
        if (jp == null) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Menyimpan jenis pajak...", "Jenis pajak tersimpan",
                () -> Modul34ApiClient.await(transaksiApi.createJenisPajakAsync(jp)),
                created -> loadJenisPajak(),
                null,
                () -> panel.setMutationBusy(false));
    }

    private void editPajakFlow() {
        if (!requireOperatorRole()) return;
        JenisPajak selected = panel.getSelectedPajak();
        if (selected == null) {
            JOptionPane.showMessageDialog(panel, "Pilih baris jenis pajak terlebih dahulu.", "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JenisPajak updated = panel.showPajakFormDialog(selected);
        if (updated == null) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Memperbarui jenis pajak...", "Jenis pajak diperbarui",
                () -> Modul34ApiClient.await(transaksiApi.updateJenisPajakAsync(updated)),
                res -> loadJenisPajak(),
                null,
                () -> panel.setMutationBusy(false));
    }

    private void deletePajakFlow() {
        if (!requireOperatorRole()) return;
        JenisPajak selected = panel.getSelectedPajak();
        if (selected == null) {
            JOptionPane.showMessageDialog(panel, "Pilih baris jenis pajak yang akan dihapus.", "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(panel,
                "Hapus jenis pajak \"" + selected.getKodePajak() + " - " + selected.getNamaPajak() + "\"?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Menghapus jenis pajak...", "Jenis pajak dihapus",
                () -> {
                    Modul34ApiClient.await(transaksiApi.deleteJenisPajakAsync(selected.getId()));
                    return null;
                },
                ignored -> loadJenisPajak(),
                null,
                () -> panel.setMutationBusy(false));
    }

    public void loadMetodePembayaran() {
        TransaksiEscrowWorker.run(
                panel,
                panel.getProgressBar(),
                "Memuat metode pembayaran...",
                "Metode pembayaran siap",
                () -> Modul34ApiClient.await(transaksiApi.listMetodePembayaranAsync()),
                list -> {
                    panel.setMetodeList(list);
                    recalculatePreviewQuietly();
                },
                err -> {
                    if (err instanceof ApiException apiEx && apiEx.getStatusCode() == 404) {
                        panel.setMetodeList(List.of());
                        return;
                    }
                    BidderSesiWorker.showIndonesianErrorDialog(panel, err);
                });
    }

    private void addMetodeFlow() {
        if (!requireOperatorRole()) return;
        MetodePembayaran mp = panel.showMetodeFormDialog(null);
        if (mp == null) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Menyimpan metode pembayaran...", "Metode tersimpan",
                () -> Modul34ApiClient.await(transaksiApi.createMetodePembayaranAsync(mp)),
                created -> loadMetodePembayaran(),
                null,
                () -> panel.setMutationBusy(false));
    }

    private void editMetodeFlow() {
        if (!requireOperatorRole()) return;
        MetodePembayaran selected = panel.getSelectedMetode();
        if (selected == null) {
            JOptionPane.showMessageDialog(panel, "Pilih baris metode pembayaran terlebih dahulu.", "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        MetodePembayaran updated = panel.showMetodeFormDialog(selected);
        if (updated == null) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Memperbarui metode pembayaran...", "Metode diperbarui",
                () -> Modul34ApiClient.await(transaksiApi.updateMetodePembayaranAsync(updated)),
                res -> loadMetodePembayaran(),
                null,
                () -> panel.setMutationBusy(false));
    }

    private void deleteMetodeFlow() {
        if (!requireOperatorRole()) return;
        MetodePembayaran selected = panel.getSelectedMetode();
        if (selected == null) {
            JOptionPane.showMessageDialog(panel, "Pilih baris metode pembayaran yang akan dihapus.", "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(panel,
                "Hapus metode pembayaran \"" + selected.getNamaMetode() + "\"?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        panel.setMutationBusy(true);
        TransaksiEscrowWorker.run(
                panel, panel.getProgressBar(),
                "Menghapus metode pembayaran...", "Metode dihapus",
                () -> {
                    Modul34ApiClient.await(transaksiApi.deleteMetodePembayaranAsync(selected.getId()));
                    return null;
                },
                ignored -> loadMetodePembayaran(),
                null,
                () -> panel.setMutationBusy(false));
    }
}
