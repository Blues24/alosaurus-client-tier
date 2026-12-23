package controller;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.google.gson.JsonObject;

import api.Modul34ApiClient;
import api.Modul34ApiClient.ApiException;
import api.Modul34ApiClient.LoginResult;
import api.Modul34ApiClient.PagedList;
import api.Modul34AuthApi;
import api.Modul34BidderApi;
import api.Modul34SesiApi;
import api.Modul34WsListener;
import config.Modul34Config;
import model.Bidder;
import model.SesiDetail;
import model.SesiLelang;
import service.AuthSessionService;
import view.BidderPanel;
import view.BidderPanel.BidderFormResult;
import view.BidderPanel.LoginCredentials;
import view.SesiLelangPanel;
import worker.BidderSesiWorker;

/**
 * Controller Modul 3: mengorkestrasi BidderPanel, SesiLelangPanel, REST API async (:8081),
 * dan sinkronisasi realtime WebSocket (:8080/ws).
 */
public class BidderSesiController {
    private final BidderPanel bidderPanel;
    private final SesiLelangPanel sesiPanel;
    private final AuthSessionService sessionService;
    private final Modul34AuthApi authApi;
    private final Modul34BidderApi bidderApi;
    private final Modul34SesiApi sesiApi;

    private Modul34WsListener wsListener;
    private final Timer countdownTimer;

    private int bidderPage = 1;
    private int bidderLimit = Modul34Config.DEFAULT_PAGE_SIZE;
    private int bidderTotalPages = 1;
    private String lastBidderQueryKey = "";
    private boolean suppressBidderFilterEvents = false;
    private BidderSesiWorker<?> activeBidderWorker;

    private int sesiPage = 1;
    private int sesiLimit = Modul34Config.DEFAULT_PAGE_SIZE;
    private int sesiTotalPages = 1;
    private String lastSesiQueryKey = "";
    private boolean suppressSesiFilterEvents = false;
    private BidderSesiWorker<?> activeSesiWorker;

    private BidderSesiWorker<?> activeDetailWorker;
    private final AtomicLong detailRequestSeq = new AtomicLong(0);
    private SesiDetail currentDetail;

    private final Consumer<Bidder> sessionListener;
    private Consumer<SesiLelang> onSettleRequested;
    private Runnable onAuctionSettledGlobal;

    public BidderSesiController(BidderPanel bidderPanel, SesiLelangPanel sesiPanel, Modul34ApiClient apiClient) {
        this(bidderPanel, sesiPanel, apiClient.getSessionService(), apiClient, apiClient, apiClient);
    }

    /** Konstruktor DIP/ISP: memungkinkan injeksi mock/fake untuk pengujian terisolasi. */
    public BidderSesiController(BidderPanel bidderPanel, SesiLelangPanel sesiPanel,
                                AuthSessionService sessionService,
                                Modul34AuthApi authApi,
                                Modul34BidderApi bidderApi,
                                Modul34SesiApi sesiApi) {
        this.bidderPanel = bidderPanel;
        this.sesiPanel = sesiPanel;
        this.sessionService = sessionService;
        this.authApi = authApi;
        this.bidderApi = bidderApi;
        this.sesiApi = sesiApi;

        Runnable handle401 = this::handleUnauthorizedSession;
        BidderSesiWorker.registerUnauthorizedHandler(bidderPanel, handle401);
        BidderSesiWorker.registerUnauthorizedHandler(sesiPanel, handle401);

        this.sessionListener = bidder -> SwingUtilities.invokeLater(() -> {
            if (bidder == null && wsListener != null) {
                wsListener.setAuthCredentials(null, 0);
            }
            updateRoleBoundControls();
        });
        sessionService.addSessionListener(sessionListener);

        this.countdownTimer = new Timer(1000, e -> {
            if (!sesiPanel.isShowing()) {
                return;
            }
            if (sesiPanel.hasActiveCountdownRows()) {
                sesiPanel.refreshCountdowns();
            }
            if (currentDetail != null) {
                String st = currentDetail.getStatusSesi();
                if (!"Selesai".equalsIgnoreCase(st) && !"Dibatalkan".equalsIgnoreCase(st)) {
                    sesiPanel.updateDetailCountdown(currentDetail);
                }
            }
        });
        this.countdownTimer.start();

        wireBidderEvents();
        wireSesiEvents();
        updateRoleBoundControls();
    }

    public void setOnSettleRequested(Consumer<SesiLelang> callback) {
        this.onSettleRequested = callback;
    }

    public void setOnAuctionSettledCallback(Runnable callback) {
        this.onAuctionSettledGlobal = callback;
    }

    /** Membuat callback WS untuk dipakai oleh Modul34WsListener internal maupun eksternal. */
    public Modul34WsListener.EventCallback createWsEventCallback() {
        return new Modul34WsListener.EventCallback() {
            @Override
            public void onConnectionChanged(boolean connected, String statusMessage) {
                bidderPanel.setWebSocketConnected(connected, statusMessage);
                sesiPanel.setWebSocketConnected(connected, statusMessage);
            }

            @Override
            public void onAuctionSettled(long sesiId, Long transaksiId, Long totalBayar, JsonObject payload) {
                updateSessionStatusInView(sesiId, "Selesai");
                if (sessionService.isAuthenticated()) {
                    refreshProfileMe();
                }
                if (onAuctionSettledGlobal != null) {
                    onAuctionSettledGlobal.run();
                }
            }

            @Override
            public void onAuctionEnded(long sesiId, String reason, JsonObject payload) {
                updateSessionStatusInView(sesiId, "Dibatalkan");
            }

            @Override
            public void onBidPlaced(long sesiId, long hargaSaatIni, Long bidderId,
                                    Instant extendedUntil, JsonObject payload) {
                String namaBidder = extractWinnerName(payload);
                applyBidPlaced(sesiId, hargaSaatIni, bidderId, namaBidder, extendedUntil);
            }
        };
    }

    /** Menghubungkan controller ke Modul34WsListener (ws://127.0.0.1:8080/ws). */
    public void connectWebSocket() {
        if (wsListener != null) {
            wsListener.shutdown();
        }
        wsListener = new Modul34WsListener(Modul34Config.WS_URL, createWsEventCallback());
        Bidder active = sessionService.getActiveBidder();
        if (sessionService.isAuthenticated() && active != null) {
            wsListener.setAuthCredentials(sessionService.getBearerToken(), active.getIdBidder());
        }
        wsListener.connect();
    }

    /** Dipanggil saat frame/panel ditutup agar thread reconnect, worker, & timer berhenti bersih. */
    public void shutdown() {
        countdownTimer.stop();
        sessionService.removeSessionListener(sessionListener);
        BidderSesiWorker.registerUnauthorizedHandler(bidderPanel, null);
        BidderSesiWorker.registerUnauthorizedHandler(sesiPanel, null);
        if (activeBidderWorker != null) activeBidderWorker.cancel(true);
        if (activeSesiWorker != null) activeSesiWorker.cancel(true);
        if (activeDetailWorker != null) activeDetailWorker.cancel(true);
        if (wsListener != null) wsListener.shutdown();
    }

    /** Handler terpusat saat server mengembalikan HTTP 401. */
    public void handleUnauthorizedSession() {
        if (sessionService.isAuthenticated() || sessionService.getActiveBidder() != null) {
            sessionService.clearSession();
        }
    }

    private boolean requireOperatorRole(java.awt.Component parent) {
        if (!sessionService.isOperatorOrAdmin()) {
            JOptionPane.showMessageDialog(parent,
                    "Akses ditolak. Operasi ini hanya tersedia untuk akun dengan role operator atau admin.",
                    "Akses Ditolak (403)", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Bidder Panel Wiring & Actions
    // -------------------------------------------------------------------------

    private void wireBidderEvents() {
        bidderPanel.getLoginButton().addActionListener(e -> performLoginFlow());
        bidderPanel.getRefreshMeButton().addActionListener(e -> refreshProfileMe());
        bidderPanel.getSearchButton().addActionListener(e -> { bidderPage = 1; loadBidders(); });
        bidderPanel.getSearchField().addActionListener(e -> { bidderPage = 1; loadBidders(); });
        bidderPanel.getStatusFilter().addActionListener(e -> {
            if (!suppressBidderFilterEvents) {
                bidderPage = 1;
                loadBidders();
            }
        });
        bidderPanel.getRoleFilter().addActionListener(e -> {
            if (!suppressBidderFilterEvents) {
                bidderPage = 1;
                loadBidders();
            }
        });
        bidderPanel.getResetFilterButton().addActionListener(e -> {
            suppressBidderFilterEvents = true;
            try {
                bidderPanel.getSearchField().setText("");
                bidderPanel.getStatusFilter().setSelectedIndex(0);
                bidderPanel.getRoleFilter().setSelectedIndex(0);
            } finally {
                suppressBidderFilterEvents = false;
            }
            bidderPage = 1;
            loadBidders();
        });
        bidderPanel.getRefreshButton().addActionListener(e -> loadBidders());
        bidderPanel.getAddButton().addActionListener(e -> createBidderFlow());
        bidderPanel.getEditButton().addActionListener(e -> editBidderFlow());
        bidderPanel.getDeleteButton().addActionListener(e -> deleteBidderFlow());

        bidderPanel.getFirstPageBtn().addActionListener(e -> { bidderPage = 1; loadBidders(); });
        bidderPanel.getPrevPageBtn().addActionListener(e -> {
            resetBidderPageIfQueryChanged();
            if (bidderPage > 1) bidderPage--;
            loadBidders();
        });
        bidderPanel.getNextPageBtn().addActionListener(e -> {
            if (!resetBidderPageIfQueryChanged() && bidderPage < bidderTotalPages) bidderPage++;
            loadBidders();
        });
        bidderPanel.getLastPageBtn().addActionListener(e -> {
            if (!resetBidderPageIfQueryChanged()) bidderPage = bidderTotalPages;
            loadBidders();
        });
        bidderPanel.getPageSizeCombo().addActionListener(e -> {
            Integer selected = (Integer) bidderPanel.getPageSizeCombo().getSelectedItem();
            if (selected != null && selected != bidderLimit) {
                bidderLimit = selected;
                bidderPage = 1;
                loadBidders();
            }
        });
    }

    private String currentBidderQueryKey() {
        return bidderPanel.getSearchField().getText().trim() + "|"
                + bidderPanel.getStatusFilter().getSelectedItem() + "|"
                + bidderPanel.getRoleFilter().getSelectedItem();
    }

    private boolean resetBidderPageIfQueryChanged() {
        String now = currentBidderQueryKey();
        if (!now.equals(lastBidderQueryKey)) {
            bidderPage = 1;
            return true;
        }
        return false;
    }

    public void performLoginFlow() {
        LoginCredentials creds = bidderPanel.showLoginDialog();
        if (creds == null) return;

        bidderPanel.getLoginButton().setEnabled(false);
        BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Mengautentikasi ke backend Go...",
                "Login berhasil",
                () -> {
                    LoginResult res = Modul34ApiClient.await(
                            authApi.loginAsync(creds.bidderId, creds.email, creds.password));
                    if (res.token == null || res.token.isBlank()) {
                        throw new ApiException(401, "Server tidak mengembalikan token autentikasi.");
                    }
                    if (res.bidder == null) {
                        res.bidder = Modul34ApiClient.await(authApi.getBidderMeWithTokenAsync(res.token));
                    }
                    if (res.bidder == null) {
                        throw new ApiException(401, "Profil bidder tidak dapat dimuat setelah login.");
                    }
                    return res;
                },
                res -> {
                    // Commit sesi secara atomik di EDT; listener AuthSessionService ikut menyegarkan UI.
                    sessionService.setSession(res.token, res.bidder);
                    if (wsListener != null) {
                        wsListener.setAuthCredentials(res.token, res.bidder.getIdBidder());
                    }
                    loadActiveAuctions();
                    JOptionPane.showMessageDialog(bidderPanel,
                            "Login berhasil sebagai " + res.bidder.getNamaBidder()
                                    + " (role: " + res.bidder.getRole() + ").",
                            "Autentikasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
                },
                null,
                () -> bidderPanel.getLoginButton().setEnabled(true));
    }

    public void refreshProfileMe() {
        if (!sessionService.isAuthenticated()) {
            JOptionPane.showMessageDialog(bidderPanel,
                    "Silakan login terlebih dahulu untuk mengambil profil aktif.",
                    "Belum Login", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Memperbarui profil & saldo...",
                "Profil diperbarui",
                () -> Modul34ApiClient.await(authApi.getBidderMeAsync()),
                bidder -> {
                    if (bidder != null) {
                        sessionService.updateActiveBidder(bidder);
                    }
                });
    }

    public void loadBidders() {
        if (activeBidderWorker != null && !activeBidderWorker.isDone()) {
            activeBidderWorker.cancel(true);
        }
        resetBidderPageIfQueryChanged();
        String search = bidderPanel.getSearchField().getText();
        String status = (String) bidderPanel.getStatusFilter().getSelectedItem();
        String role = (String) bidderPanel.getRoleFilter().getSelectedItem();
        lastBidderQueryKey = currentBidderQueryKey();
        int reqPage = bidderPage;
        int reqLimit = bidderLimit;

        activeBidderWorker = BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Memuat data bidder (hal " + reqPage + ")...",
                "Data bidder siap",
                () -> Modul34ApiClient.await(bidderApi.listBiddersAsync(reqPage, reqLimit, search, status, role)),
                paged -> {
                    bidderPage = paged.page;
                    bidderTotalPages = paged.totalPages;
                    bidderPanel.setBidders(paged.items, paged.totalRecords, paged.page, paged.totalPages);
                    bidderPanel.setEmptyMessage(paged.items.isEmpty()
                            ? "Tidak ada bidder yang cocok dengan filter pencarian."
                            : "");
                },
                err -> {
                    if (err instanceof ApiException apiEx && apiEx.getStatusCode() == 404) {
                        bidderPanel.setBidders(List.of(), 0, 1, 1);
                        bidderPanel.setEmptyMessage("Endpoint CRUD /api/v1/bidders belum tersedia pada handler_modul34.go.");
                        return;
                    }
                    BidderSesiWorker.showIndonesianErrorDialog(bidderPanel, err);
                });
    }

    private void createBidderFlow() {
        if (!requireOperatorRole(bidderPanel)) return;
        BidderFormResult form = bidderPanel.showBidderFormDialog(null);
        if (form == null) return;
        bidderPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Menyimpan bidder baru...",
                "Bidder tersimpan",
                () -> Modul34ApiClient.await(bidderApi.createBidderAsync(form.bidder, form.password)),
                created -> {
                    JOptionPane.showMessageDialog(bidderPanel,
                            "Bidder baru berhasil ditambahkan.",
                            "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    loadBidders();
                },
                null,
                () -> bidderPanel.setMutationBusy(false));
    }

    private void editBidderFlow() {
        if (!requireOperatorRole(bidderPanel)) return;
        Bidder selected = bidderPanel.getSelectedBidder();
        if (selected == null) {
            JOptionPane.showMessageDialog(bidderPanel,
                    "Pilih satu baris bidder pada tabel terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BidderFormResult form = bidderPanel.showBidderFormDialog(selected);
        if (form == null) return;
        bidderPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Memperbarui bidder #" + selected.getIdBidder() + "...",
                "Bidder diperbarui",
                () -> Modul34ApiClient.await(bidderApi.updateBidderAsync(form.bidder)),
                updated -> {
                    JOptionPane.showMessageDialog(bidderPanel,
                            "Data bidder #" + selected.getIdBidder() + " berhasil diperbarui.",
                            "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    loadBidders();
                },
                null,
                () -> bidderPanel.setMutationBusy(false));
    }

    private void deleteBidderFlow() {
        if (!requireOperatorRole(bidderPanel)) return;
        Bidder selected = bidderPanel.getSelectedBidder();
        if (selected == null) {
            JOptionPane.showMessageDialog(bidderPanel,
                    "Pilih satu baris bidder yang akan dihapus.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(bidderPanel,
                "Hapus akun bidder \"" + selected.getNamaBidder() + "\" (#" + selected.getIdBidder() + ")?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        bidderPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                bidderPanel,
                bidderPanel.getProgressBar(),
                "Menghapus bidder...",
                "Bidder dihapus",
                () -> {
                    Modul34ApiClient.await(bidderApi.deleteBidderAsync(selected.getIdBidder()));
                    return null;
                },
                ignored -> loadBidders(),
                null,
                () -> bidderPanel.setMutationBusy(false));
    }

    // -------------------------------------------------------------------------
    // Sesi Lelang Panel Wiring & Actions
    // -------------------------------------------------------------------------

    private void wireSesiEvents() {
        sesiPanel.getLoadLiveButton().addActionListener(e -> loadActiveAuctions());
        sesiPanel.getSearchButton().addActionListener(e -> { sesiPage = 1; loadSesiPaginated(); });
        sesiPanel.getSearchField().addActionListener(e -> { sesiPage = 1; loadSesiPaginated(); });
        sesiPanel.getStatusFilter().addActionListener(e -> {
            if (!suppressSesiFilterEvents) {
                sesiPage = 1;
                loadSesiPaginated();
            }
        });
        sesiPanel.getResetFilterButton().addActionListener(e -> {
            suppressSesiFilterEvents = true;
            try {
                sesiPanel.getSearchField().setText("");
                sesiPanel.getStatusFilter().setSelectedIndex(0);
            } finally {
                suppressSesiFilterEvents = false;
            }
            sesiPage = 1;
            loadSesiPaginated();
        });
        sesiPanel.getRefreshButton().addActionListener(e -> loadSesiPaginated());
        sesiPanel.getAddButton().addActionListener(e -> createSesiFlow());
        sesiPanel.getEditButton().addActionListener(e -> editSesiFlow());
        sesiPanel.getDeleteButton().addActionListener(e -> deleteSesiFlow());

        sesiPanel.getFirstPageBtn().addActionListener(e -> { sesiPage = 1; loadSesiPaginated(); });
        sesiPanel.getPrevPageBtn().addActionListener(e -> {
            resetSesiPageIfQueryChanged();
            if (sesiPage > 1) sesiPage--;
            loadSesiPaginated();
        });
        sesiPanel.getNextPageBtn().addActionListener(e -> {
            if (!resetSesiPageIfQueryChanged() && sesiPage < sesiTotalPages) sesiPage++;
            loadSesiPaginated();
        });
        sesiPanel.getLastPageBtn().addActionListener(e -> {
            if (!resetSesiPageIfQueryChanged()) sesiPage = sesiTotalPages;
            loadSesiPaginated();
        });
        sesiPanel.getPageSizeCombo().addActionListener(e -> {
            Integer selected = (Integer) sesiPanel.getPageSizeCombo().getSelectedItem();
            if (selected != null && selected != sesiLimit) {
                sesiLimit = selected;
                sesiPage = 1;
                loadSesiPaginated();
            }
        });

        sesiPanel.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                SesiLelang selected = sesiPanel.getSelectedSesi();
                if (selected != null) {
                    loadAuctionDetail(selected);
                }
            }
        });
        sesiPanel.getDetailRefreshBtn().addActionListener(e -> {
            SesiLelang selected = sesiPanel.getSelectedSesi();
            if (selected != null) {
                loadAuctionDetail(selected);
            } else if (currentDetail != null && currentDetail.getSesiId() > 0) {
                loadAuctionDetailById(currentDetail.getSesiId(), null);
            }
        });
        sesiPanel.getDetailSettleBtn().addActionListener(e -> {
            if (!requireOperatorRole(sesiPanel)) return;
            SesiLelang selected = sesiPanel.getSelectedSesi();
            if (selected == null) {
                JOptionPane.showMessageDialog(sesiPanel,
                        "Pilih sesi lelang terlebih dahulu.",
                        "Pilih Sesi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (onSettleRequested != null) {
                onSettleRequested.accept(selected);
            }
        });
    }

    private String currentSesiQueryKey() {
        return sesiPanel.getSearchField().getText().trim() + "|"
                + sesiPanel.getStatusFilter().getSelectedItem();
    }

    private boolean resetSesiPageIfQueryChanged() {
        String now = currentSesiQueryKey();
        if (!now.equals(lastSesiQueryKey)) {
            sesiPage = 1;
            return true;
        }
        return false;
    }

    /** Memanggil live endpoint GET /api/v1/auctions. */
    public void loadActiveAuctions() {
        if (!sessionService.isAuthenticated()) {
            sesiPage = 1;
            sesiTotalPages = 1;
            sesiPanel.setSessions(List.of(), 0, 1, 1);
            return;
        }
        if (activeSesiWorker != null && !activeSesiWorker.isDone()) {
            activeSesiWorker.cancel(true);
        }
        activeSesiWorker = BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Memuat sesi lelang aktif...",
                "Sesi aktif termuat",
                () -> Modul34ApiClient.await(sesiApi.getActiveAuctionsAsync()),
                list -> {
                    sesiPage = 1;
                    sesiTotalPages = 1;
                    sesiPanel.setSessions(list, list.size(), 1, 1);
                    if (!list.isEmpty()) {
                        sesiPanel.getTable().setRowSelectionInterval(0, 0);
                    }
                });
    }

    /** Memanggil endpoint paginasi CRUD sesi lelang (50k rows ready) dengan fallback ke /api/v1/auctions. */
    public void loadSesiPaginated() {
        if (activeSesiWorker != null && !activeSesiWorker.isDone()) {
            activeSesiWorker.cancel(true);
        }
        resetSesiPageIfQueryChanged();
        String search = sesiPanel.getSearchField().getText();
        String status = (String) sesiPanel.getStatusFilter().getSelectedItem();
        lastSesiQueryKey = currentSesiQueryKey();
        int reqPage = sesiPage;
        int reqLimit = sesiLimit;

        activeSesiWorker = BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Memuat sesi lelang (hal " + reqPage + ")...",
                "Sesi lelang siap",
                () -> Modul34ApiClient.await(sesiApi.listSesiLelangAsync(reqPage, reqLimit, search, status)),
                (PagedList<SesiLelang> paged) -> {
                    sesiPage = paged.page;
                    sesiTotalPages = paged.totalPages;
                    sesiPanel.setSessions(paged.items, paged.totalRecords, paged.page, paged.totalPages);
                },
                err -> {
                    if (err instanceof ApiException apiEx && apiEx.getStatusCode() == 404) {
                        loadActiveAuctions();
                        return;
                    }
                    BidderSesiWorker.showIndonesianErrorDialog(sesiPanel, err);
                });
    }

    private void loadAuctionDetail(SesiLelang fallbackSesi) {
        currentDetail = SesiDetail.fromSesi(fallbackSesi);
        sesiPanel.showDetail(currentDetail);
        loadAuctionDetailById(fallbackSesi.getId(), fallbackSesi);
    }

    private void loadAuctionDetailById(long sesiId, SesiLelang fallbackSesi) {
        if (activeDetailWorker != null && !activeDetailWorker.isDone()) {
            activeDetailWorker.cancel(true);
        }
        final long reqSeq = detailRequestSeq.incrementAndGet();

        activeDetailWorker = BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Memuat detail sesi #" + sesiId + "...",
                "Detail sesi #" + sesiId + " siap",
                () -> Modul34ApiClient.await(sesiApi.getAuctionDetailAsync(sesiId)),
                detail -> {
                    if (reqSeq != detailRequestSeq.get()) {
                        return; // Respons usang diabaikan (race-condition guard)
                    }
                    // Pertahankan sesiId secara eksplisit (mengatasi struct embedding quirk Go backend)
                    detail.setSesiId(sesiId);
                    if (fallbackSesi != null && detail.getExtendedUntil() == null) {
                        detail.setExtendedUntilIfNonNull(fallbackSesi.getExtendedUntil());
                    }
                    currentDetail = detail;
                    sesiPanel.showDetail(detail);
                },
                err -> {
                    if (reqSeq != detailRequestSeq.get()) {
                        return;
                    }
                    if (fallbackSesi != null) {
                        SesiDetail fb = SesiDetail.fromSesi(fallbackSesi);
                        currentDetail = fb;
                        sesiPanel.showDetail(fb);
                    } else {
                        BidderSesiWorker.showIndonesianErrorDialog(sesiPanel, err);
                    }
                });
    }

    private void createSesiFlow() {
        if (!requireOperatorRole(sesiPanel)) return;
        SesiLelang s = sesiPanel.showSesiFormDialog(null);
        if (s == null) return;
        sesiPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Menyimpan sesi lelang baru...",
                "Sesi lelang tersimpan",
                () -> Modul34ApiClient.await(sesiApi.createSesiLelangAsync(s)),
                created -> {
                    JOptionPane.showMessageDialog(sesiPanel,
                            "Sesi lelang berhasil dibuat.",
                            "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    loadSesiPaginated();
                },
                null,
                () -> sesiPanel.setMutationBusy(false));
    }

    private void editSesiFlow() {
        if (!requireOperatorRole(sesiPanel)) return;
        SesiLelang selected = sesiPanel.getSelectedSesi();
        if (selected == null) {
            JOptionPane.showMessageDialog(sesiPanel,
                    "Pilih sesi lelang pada tabel terlebih dahulu.",
                    "Pilih Sesi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SesiLelang updated = sesiPanel.showSesiFormDialog(selected);
        if (updated == null) return;
        sesiPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Memperbarui sesi #" + selected.getId() + "...",
                "Sesi diperbarui",
                () -> Modul34ApiClient.await(sesiApi.updateSesiLelangAsync(updated)),
                res -> loadSesiPaginated(),
                null,
                () -> sesiPanel.setMutationBusy(false));
    }

    private void deleteSesiFlow() {
        if (!requireOperatorRole(sesiPanel)) return;
        SesiLelang selected = sesiPanel.getSelectedSesi();
        if (selected == null) {
            JOptionPane.showMessageDialog(sesiPanel,
                    "Pilih sesi lelang yang ingin dihapus.",
                    "Pilih Sesi", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(sesiPanel,
                "Hapus Sesi Lelang #" + selected.getId() + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        sesiPanel.setMutationBusy(true);
        BidderSesiWorker.run(
                sesiPanel,
                sesiPanel.getProgressBar(),
                "Menghapus sesi #" + selected.getId() + "...",
                "Sesi dihapus",
                () -> {
                    Modul34ApiClient.await(sesiApi.deleteSesiLelangAsync(selected.getId()));
                    return null;
                },
                ignored -> loadSesiPaginated(),
                null,
                () -> sesiPanel.setMutationBusy(false));
    }

    // -------------------------------------------------------------------------
    // Realtime WS State Sync (EDT-safe)
    // -------------------------------------------------------------------------

    public void updateSessionStatusInView(long sesiId, String newStatus) {
        if (sesiId <= 0) return;
        List<SesiLelang> rows = sesiPanel.getCurrentRows();
        for (int i = 0; i < rows.size(); i++) {
            SesiLelang s = rows.get(i);
            if (s.getId() == sesiId) {
                s.setStatusSesi(newStatus);
                sesiPanel.notifyRowUpdated(i);
                break;
            }
        }
        if (currentDetail != null && currentDetail.getSesiId() == sesiId) {
            currentDetail.setStatusSesi(newStatus);
            sesiPanel.showDetail(currentDetail);
        }
    }

    public void applyBidPlaced(long sesiId, long hargaSaatIni, Long bidderId, Instant extendedUntil) {
        applyBidPlaced(sesiId, hargaSaatIni, bidderId, null, extendedUntil);
    }

    public void applyBidPlaced(long sesiId, long hargaSaatIni, Long bidderId,
                               String namaBidder, Instant extendedUntil) {
        if (sesiId <= 0) return;
        List<SesiLelang> rows = sesiPanel.getCurrentRows();
        for (int i = 0; i < rows.size(); i++) {
            SesiLelang s = rows.get(i);
            if (s.getId() == sesiId) {
                if (hargaSaatIni > 0) s.setHargaSaatIni(hargaSaatIni);
                if (bidderId != null && bidderId > 0) s.setIdPemenangSementara(bidderId);
                // PENTING: Jangan pernah menimpa extended_until yang sudah ada dengan null.
                s.setExtendedUntilIfNonNull(extendedUntil);
                sesiPanel.notifyRowUpdated(i);
                break;
            }
        }
        if (currentDetail != null && currentDetail.getSesiId() == sesiId) {
            if (hargaSaatIni > 0) currentDetail.setHargaSaatIni(hargaSaatIni);
            boolean winnerChanged = bidderId != null && bidderId > 0
                    && !bidderId.equals(currentDetail.getIdPemenangSementara());
            if (bidderId != null && bidderId > 0) {
                currentDetail.setIdPemenangSementara(bidderId);
            }
            if (namaBidder != null && !namaBidder.isBlank()) {
                currentDetail.setNamaPemenang(namaBidder.trim());
            } else if (winnerChanged) {
                // Hindari menampilkan nama pemenang lama saat pemenang sementara berpindah.
                currentDetail.setNamaPemenang(null);
            }
            currentDetail.incrementJumlahBid();
            currentDetail.setExtendedUntilIfNonNull(extendedUntil);
            sesiPanel.showDetail(currentDetail);
        }
    }

    private static String extractWinnerName(JsonObject payload) {
        if (payload == null) return null;
        for (String key : new String[] { "nama_bidder", "nama_pemenang", "bidder", "name" }) {
            if (payload.has(key) && !payload.get(key).isJsonNull() && payload.get(key).isJsonPrimitive()) {
                return payload.get(key).getAsString();
            }
        }
        return null;
    }

    public void updateRoleBoundControls() {
        Bidder active = sessionService.getActiveBidder();
        boolean isOpOrAdmin = sessionService.isOperatorOrAdmin();
        bidderPanel.updateActiveSession(active);
        bidderPanel.setOperatorControlsEnabled(isOpOrAdmin);
        sesiPanel.setOperatorControlsEnabled(isOpOrAdmin);
    }
}
