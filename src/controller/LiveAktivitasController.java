package controller;

import api.Modul56ApiClient;
import api.WebSocketClientHandler;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import model.KlaimFlashSale;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;
import worker.LiveDataWorker;

import javax.swing.SwingUtilities;
import java.net.URI;
import java.util.List;
import java.util.function.Consumer;

public class LiveAktivitasController {
    public interface EventListener {
        void onConnected();
        void onDisconnected(String reason);
        void onEvent(String eventType, JsonObject payload);
        void onError(String message);
    }

    private final Modul56ApiClient apiClient;
    private final Gson gson = new Gson();
    private WebSocketClientHandler wsClient;

    public LiveAktivitasController(Modul56ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public String getApiBaseUrl() {
        return apiClient.getBaseUrl();
    }

    public void connectWebSocket(String wsUrl, EventListener listener) {
        connectWebSocket(wsUrl, WebSocketClientHandler.DEFAULT_MAX_RETRIES, listener);
    }

    public void connectWebSocket(String wsUrl, int maxRetries, EventListener listener) {
        if (wsClient != null && wsClient.isOpen()) {
            return;
        }
        if (wsClient != null) {
            wsClient.shutdown();
            wsClient = null;
        }
        wsClient = new WebSocketClientHandler(
                URI.create(wsUrl),
                raw -> handleMessage(raw, listener),
                connected -> {
                    if (listener == null) return;
                    SwingUtilities.invokeLater(() -> {
                        if (connected) listener.onConnected();
                        else listener.onDisconnected(null);
                    });
                },
                maxRetries,
                err -> {
                    if (listener != null) {
                        SwingUtilities.invokeLater(() -> listener.onError(err));
                    }
                });
        wsClient.connect();
    }

    private void handleMessage(String message, EventListener listener) {
        if (listener == null || message == null || message.isBlank()) return;
        try {
            JsonElement parsed = gson.fromJson(message, JsonElement.class);
            if (parsed == null || !parsed.isJsonObject()) {
                emitFallback(message, listener);
                return;
            }
            JsonObject obj = parsed.getAsJsonObject();
            String eventName;
            JsonObject payload;
            // Unwrap alosaurus-wss push envelope: {"action":"push","data":{"<event>":{...}}}
            if (obj.has("action") && !obj.get("action").isJsonNull()
                    && "push".equals(obj.get("action").getAsString())
                    && obj.has("data") && obj.get("data").isJsonObject()
                    && !obj.getAsJsonObject("data").entrySet().isEmpty()) {
                var entry = obj.getAsJsonObject("data").entrySet().iterator().next();
                eventName = entry.getKey();
                payload = entry.getValue().isJsonObject() ? entry.getValue().getAsJsonObject() : new JsonObject();
            } else {
                eventName = obj.has("event") && !obj.get("event").isJsonNull()
                        ? obj.get("event").getAsString()
                        : (obj.has("type") && !obj.get("type").isJsonNull() ? obj.get("type").getAsString() : "notifikasi_live");
                payload = obj.has("data") && obj.get("data").isJsonObject()
                        ? obj.getAsJsonObject("data")
                        : (obj.has("payload") && obj.get("payload").isJsonObject() ? obj.getAsJsonObject("payload") : obj);
            }
            SwingUtilities.invokeLater(() -> listener.onEvent(eventName, payload));
        } catch (Exception e) {
            emitFallback(message, listener);
        }
    }

    private void emitFallback(String rawMessage, EventListener listener) {
        JsonObject fallback = new JsonObject();
        fallback.addProperty("pesan", rawMessage);
        SwingUtilities.invokeLater(() -> listener.onEvent("notifikasi_live", fallback));
    }

    private void sendEvent(String eventName, Object data) {
        if (wsClient == null || !wsClient.isOpen()) return;
        JsonObject packet = new JsonObject();
        packet.addProperty("event", eventName);
        packet.add("data", gson.toJsonTree(data));
        wsClient.send(gson.toJson(packet));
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
            sendEvent("bid_baru", saved != null ? saved : bid);
            return saved;
        }, onSuccess, onError).execute();
    }

    public void kirimKlaimFlashSale(KlaimFlashSale klaim, Consumer<KlaimFlashSale> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            KlaimFlashSale saved = apiClient.createKlaimFlashSale(klaim);
            sendEvent("klaim_flash_sale", saved != null ? saved : klaim);
            return saved;
        }, onSuccess, onError).execute();
    }

    public void kirimNotifikasi(NotifikasiLive notif, Consumer<NotifikasiLive> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            NotifikasiLive saved = apiClient.createNotifikasiLive(notif);
            sendEvent("notifikasi_live", saved != null ? saved : notif);
            return saved;
        }, onSuccess, onError).execute();
    }

    public void tambahMutasiEscrow(MutasiEscrow mutasi, Consumer<MutasiEscrow> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.createMutasiEscrow(mutasi), onSuccess, onError).execute();
    }
}