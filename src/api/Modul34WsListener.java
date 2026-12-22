package api;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import config.Modul34Config;
import util.GsonFactory;

/**
 * Hook WebSocket minimal khusus sinkronisasi Modul 3 & Modul 4 terhadap alosaurus-wss (:8080/ws).
 * Menangani event push: auction.settled, auction.ended, dan bid.placed.
 * Seluruh pengiriman login frame dan reconnect dikelola lewat executor tunggal agar tidak memblokir EDT.
 */
public class Modul34WsListener extends WebSocketClient {
    private static final int MAX_RECONNECT_DELAY_MS = 30_000;

    public interface EventCallback {
        default void onConnectionChanged(boolean connected, String statusMessage) {}
        default void onAuctionSettled(long sesiId, Long transaksiId, Long totalBayar, JsonObject payload) {}
        default void onAuctionEnded(long sesiId, String reason, JsonObject payload) {}
        /**
         * extendedUntil bernilai null bila payload WS tidak mengirim field tersebut;
         * pemanggil DILARANG menimpa extended_until yang sudah ada dengan null.
         */
        default void onBidPlaced(long sesiId, long hargaSaatIni, Long bidderId, Instant extendedUntil, JsonObject payload) {}
    }

    private final Gson gson = GsonFactory.get();
    private final EventCallback callback;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "modul34-ws-worker");
        t.setDaemon(true);
        return t;
    });
    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);
    private final AtomicInteger reconnectAttempts = new AtomicInteger(0);
    private volatile ScheduledFuture<?> pendingReconnect;

    private volatile String authToken;
    private volatile long authUserId;
    private volatile boolean shuttingDown = false;

    public Modul34WsListener(String wsUrl, EventCallback callback) {
        super(parseWsUri(wsUrl != null && !wsUrl.isBlank() ? wsUrl : Modul34Config.WS_URL));
        this.callback = callback;
    }

    public Modul34WsListener(EventCallback callback) {
        this(Modul34Config.WS_URL, callback);
    }

    private static URI parseWsUri(String raw) {
        try {
            URI uri = new URI(raw.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!"ws".equalsIgnoreCase(scheme) && !"wss".equalsIgnoreCase(scheme))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException("URL WebSocket harus menggunakan skema ws:// atau wss://: " + raw);
            }
            return uri;
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("URL WebSocket tidak valid: " + raw, ex);
        }
    }

    public void setAuthCredentials(String token, long userId) {
        String previousToken = this.authToken;
        this.authToken = token;
        this.authUserId = userId;
        if (shuttingDown || executor.isShutdown()) {
            return;
        }
        if (token == null || token.isBlank()) {
            // Saat 401/logout dan sebelumnya terautentikasi, tutup socket agar sesi WS server ikut dicabut.
            if (previousToken != null && !previousToken.isBlank() && isOpen()) {
                executor.execute(() -> {
                    try {
                        close();
                    } catch (Exception ignored) {
                    }
                });
            }
            return;
        }
        if (isOpen()) {
            // Kirim di worker latar agar tidak pernah memblokir EDT.
            executor.execute(this::sendLoginFrame);
        }
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        reconnectAttempts.set(0);
        reconnectScheduled.set(false);
        ScheduledFuture<?> pending = pendingReconnect;
        if (pending != null) {
            pending.cancel(false);
            pendingReconnect = null;
        }
        if (authToken != null && !authToken.isBlank()) {
            sendLoginFrame();
        }
        notifyConnection(true, "Terhubung ke WS");
    }

    private void sendLoginFrame() {
        if (shuttingDown || !isOpen() || authToken == null || authToken.isBlank()) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("token", authToken);
        payload.put("userId", authUserId);

        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("action", "login");
        frame.put("id", 1);
        frame.put("payload", payload);

        try {
            send(gson.toJson(frame));
        } catch (Exception ex) {
            notifyConnection(false, "Gagal autentikasi WS: " + ex.getMessage());
        }
    }

    @Override
    public void onMessage(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        try {
            JsonElement rootEl = JsonParser.parseString(message);
            if (!rootEl.isJsonObject()) {
                return;
            }
            JsonObject root = rootEl.getAsJsonObject();
            String action = getString(root, "action");
            if (!"push".equalsIgnoreCase(action)) {
                return;
            }
            if (!root.has("data") || !root.get("data").isJsonObject()) {
                return;
            }
            JsonObject data = root.getAsJsonObject("data");
            for (Map.Entry<String, JsonElement> entry : data.entrySet()) {
                String eventKey = entry.getKey();
                JsonObject payload = entry.getValue() != null && entry.getValue().isJsonObject()
                        ? entry.getValue().getAsJsonObject()
                        : new JsonObject();
                dispatchPushEvent(eventKey, payload);
            }
        } catch (Exception ex) {
            System.err.println("[Modul34 WS] Gagal parsing pesan: " + ex.getMessage());
        }
    }

    private void dispatchPushEvent(String eventKey, JsonObject payload) {
        if (callback == null) {
            return;
        }
        long sesiId = getLong(payload, 0L, "sesi_id", "sesiId", "id_sesi_lelang", "auction_id", "auctionId", "id");
        if (sesiId <= 0) {
            // Abaikan push event tanpa ID sesi valid agar tidak memicu update palsu "Sesi #0".
            return;
        }
        switch (eventKey) {
            case "auction.settled" -> {
                Long txId = getNullableLong(payload, "transaksi_id", "transaksiId", "escrow_id", "escrowId");
                Long total = getNullableLong(payload, "total_bayar_bidder", "total_bayar", "harga_terbentuk");
                SwingUtilities.invokeLater(() -> callback.onAuctionSettled(sesiId, txId, total, payload));
            }
            case "auction.ended" -> {
                String reason = getString(payload, "reason", "status", "message");
                SwingUtilities.invokeLater(() -> callback.onAuctionEnded(sesiId, reason, payload));
            }
            case "bid.placed" -> {
                long harga = getLong(payload, 0L, "harga_saat_ini", "hargaSaatIni", "amount", "nominal_bid", "price");
                Long bidderId = getNullableLong(payload, "id_bidder", "bidder_id", "bidderId", "userId");
                Instant extendedUntil = parseExtendedUntil(payload);
                SwingUtilities.invokeLater(() ->
                        callback.onBidPlaced(sesiId, harga, bidderId, extendedUntil, payload));
            }
            default -> {
                // Event modul lain diabaikan agar tetap terisolasi.
            }
        }
    }

    private Instant parseExtendedUntil(JsonObject payload) {
        String raw = getString(payload, "extended_until", "extendedUntil");
        if (raw == null || raw.isBlank() || "null".equalsIgnoreCase(raw)) {
            return null;
        }
        return GsonFactory.parseTimestamp(raw);
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        notifyConnection(false, shuttingDown ? "Terputus" : "Offline (" + (reason != null && !reason.isBlank() ? reason : code) + ")");
        if (shuttingDown || executor.isShutdown()) {
            return;
        }
        if (!reconnectScheduled.compareAndSet(false, true)) {
            return;
        }
        int attempt = reconnectAttempts.getAndIncrement();
        long delayMs = Math.min(MAX_RECONNECT_DELAY_MS,
                (long) Modul34Config.WS_RECONNECT_DELAY_MS * (1L << Math.min(attempt, 3)));
        try {
            pendingReconnect = executor.schedule(() -> {
                reconnectScheduled.set(false);
                if (!shuttingDown && !isOpen()) {
                    try {
                        reconnect();
                    } catch (Exception ignored) {
                    }
                }
            }, delayMs, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            reconnectScheduled.set(false);
        }
    }

    @Override
    public void onError(Exception ex) {
        notifyConnection(false, "Error WS: " + (ex != null ? ex.getMessage() : "unknown"));
    }

    public void shutdown() {
        shuttingDown = true;
        ScheduledFuture<?> pending = pendingReconnect;
        if (pending != null) {
            pending.cancel(true);
            pendingReconnect = null;
        }
        executor.shutdownNow();
        try {
            close();
        } catch (Exception ignored) {
        }
    }

    private void notifyConnection(boolean connected, String msg) {
        if (callback != null) {
            SwingUtilities.invokeLater(() -> callback.onConnectionChanged(connected, msg));
        }
    }

    private static String getString(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull() && obj.get(key).isJsonPrimitive()) {
                return obj.get(key).getAsString();
            }
        }
        return null;
    }

    private static long getLong(JsonObject obj, long fallback, String... keys) {
        Long val = getNullableLong(obj, keys);
        return val != null ? val : fallback;
    }

    private static Long getNullableLong(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull() && obj.get(key).isJsonPrimitive()) {
                try {
                    return obj.get(key).getAsLong();
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }
}
