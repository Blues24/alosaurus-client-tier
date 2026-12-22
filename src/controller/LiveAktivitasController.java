package controller;

import api.AlosaurusWebSocketClient;
import api.Modul56ApiClient;
import model.KlaimFlashSale;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;
import worker.LiveDataWorker;

import java.util.List;
import java.util.function.Consumer;

public class LiveAktivitasController {
    private final Modul56ApiClient apiClient;
    private AlosaurusWebSocketClient wsClient;

    public LiveAktivitasController(Modul56ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void connectWebSocket(String wsUrl, AlosaurusWebSocketClient.EventListener listener) {
        connectWebSocket(wsUrl, AlosaurusWebSocketClient.DEFAULT_MAX_RETRIES, listener);
    }

    public void connectWebSocket(String wsUrl, int maxRetries, AlosaurusWebSocketClient.EventListener listener) {
        if (wsClient != null && wsClient.isOpen()) {
            return;
        }
        if (wsClient != null) {
            wsClient.shutdown();
            wsClient = null;
        }
        wsClient = new AlosaurusWebSocketClient(wsUrl, listener, maxRetries, AlosaurusWebSocketClient.DEFAULT_RETRY_DELAY_MS);
        wsClient.connect();
    }

    public boolean isWebSocketConnected() {
        return wsClient != null && wsClient.isOpen();
    }

    public void disconnectWebSocket() {
        if (wsClient != null) {
            wsClient.shutdown();
            wsClient = null;
        }
    }

    public void loadRiwayatBid(int limit, Consumer<List<RiwayatBid>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.getRiwayatBid(limit), onSuccess, onError).execute();
    }

    public void loadKlaimFlashSale(int limit, Consumer<List<KlaimFlashSale>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.getKlaimFlashSale(limit), onSuccess, onError).execute();
    }

    public void loadNotifikasiLive(int limit, Consumer<List<NotifikasiLive>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.getNotifikasiLive(limit), onSuccess, onError).execute();
    }

    public void loadMutasiEscrow(int limit, Consumer<List<MutasiEscrow>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.getMutasiEscrow(limit), onSuccess, onError).execute();
    }

    public void kirimBid(RiwayatBid bid, Consumer<RiwayatBid> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            RiwayatBid saved = apiClient.createRiwayatBid(bid);
            if (wsClient != null && wsClient.isOpen()) {
                wsClient.sendEvent("bid_baru", saved != null ? saved : bid);
            }
            return saved;
        }, onSuccess, onError).execute();
    }

    public void kirimKlaimFlashSale(KlaimFlashSale klaim, Consumer<KlaimFlashSale> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            KlaimFlashSale saved = apiClient.createKlaimFlashSale(klaim);
            if (wsClient != null && wsClient.isOpen()) {
                wsClient.sendEvent("klaim_flash_sale", saved != null ? saved : klaim);
            }
            return saved;
        }, onSuccess, onError).execute();
    }

    public void kirimNotifikasi(NotifikasiLive notif, Consumer<NotifikasiLive> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            NotifikasiLive saved = apiClient.createNotifikasiLive(notif);
            if (wsClient != null && wsClient.isOpen()) {
                wsClient.sendEvent("notifikasi_live", saved != null ? saved : notif);
            }
            return saved;
        }, onSuccess, onError).execute();
    }

    public void tambahMutasiEscrow(MutasiEscrow mutasi, Consumer<MutasiEscrow> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.createMutasiEscrow(mutasi), onSuccess, onError).execute();
    }
}