package api;

import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class AlosaurusWebSocketClient extends WebSocketClient {
    public static final int DEFAULT_MAX_RETRIES = 5;
    public static final long DEFAULT_RETRY_DELAY_MS = 5000L;

    public interface EventListener {
        void onConnected();
        void onDisconnected(String reason);
        void onEvent(String eventType, JsonObject payload);
        void onError(String message);
    }

    private final Gson gson = new Gson();
    private final EventListener listener;
    private final int maxRetries;
    private final long retryDelayMs;
    private final AtomicInteger retryCount = new AtomicInteger(0);
    private volatile boolean shuttingDown = false;

    public AlosaurusWebSocketClient(String wsUrl, EventListener listener) {
        this(wsUrl, listener, DEFAULT_MAX_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    public AlosaurusWebSocketClient(String wsUrl, EventListener listener, int maxRetries, long retryDelayMs) {
        super(URI.create(wsUrl));
        this.listener = listener;
        this.maxRetries = Math.max(0, maxRetries);
        this.retryDelayMs = Math.max(500L, retryDelayMs);
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        retryCount.set(0);
        if (listener != null) {
            SwingUtilities.invokeLater(listener::onConnected);
        }
    }

    @Override
    public void onMessage(String message) {
        if (listener == null || message == null || message.isBlank()) return;
        try {
            JsonElement parsed = gson.fromJson(message, JsonElement.class);
            if (parsed == null || !parsed.isJsonObject()) {
                emitFallback(message);
                return;
            }
            JsonObject obj = parsed.getAsJsonObject();
            String eventName = extractEventName(obj);
            JsonObject payload = extractPayload(obj);
            SwingUtilities.invokeLater(() -> listener.onEvent(eventName, payload));
        } catch (Exception e) {
            emitFallback(message);
        }
    }

    private String extractEventName(JsonObject obj) {
        if (obj.has("event") && !obj.get("event").isJsonNull()) {
            return obj.get("event").getAsString();
        }
        if (obj.has("type") && !obj.get("type").isJsonNull()) {
            return obj.get("type").getAsString();
        }
        return "notifikasi_live";
    }

    private JsonObject extractPayload(JsonObject obj) {
        if (obj.has("data") && obj.get("data").isJsonObject()) {
            return obj.getAsJsonObject("data");
        }
        if (obj.has("payload") && obj.get("payload").isJsonObject()) {
            return obj.getAsJsonObject("payload");
        }
        return obj;
    }

    private void emitFallback(String rawMessage) {
        JsonObject fallback = new JsonObject();
        fallback.addProperty("pesan", rawMessage);
        SwingUtilities.invokeLater(() -> listener.onEvent("notifikasi_live", fallback));
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (listener != null) {
            SwingUtilities.invokeLater(() -> listener.onDisconnected(reason));
        }
        if (shuttingDown || maxRetries == 0) {
            return;
        }
        int attempt = retryCount.incrementAndGet();
        if (attempt > maxRetries) {
            return;
        }
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(retryDelayMs);
                if (!shuttingDown && !isOpen()) {
                    reconnect();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "modul56-ws-reconnect-" + attempt);
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void onError(Exception ex) {
        if (listener != null) {
            String msg = ex != null ? ex.getMessage() : "Unknown WebSocket error";
            SwingUtilities.invokeLater(() -> listener.onError(msg));
        }
    }

    public void sendEvent(String eventName, Object data) {
        if (!isOpen()) return;
        JsonObject packet = new JsonObject();
        packet.addProperty("event", eventName);
        packet.add("data", gson.toJsonTree(data));
        send(gson.toJson(packet));
    }

    public void shutdown() {
        shuttingDown = true;
        close();
    }
}