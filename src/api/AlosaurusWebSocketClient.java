package api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.SwingUtilities;
import java.net.URI;

public class AlosaurusWebSocketClient extends WebSocketClient {

    public interface EventListener {
        void onConnected();
        void onDisconnected(String reason);
        void onEvent(String eventType, JsonObject payload);
        void onError(String message);
    }

    private final Gson gson = new Gson();
    private final EventListener listener;

    public AlosaurusWebSocketClient(String wsUrl, EventListener listener) {
        super(URI.create(wsUrl));
        this.listener = listener;
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        if (listener != null) {
            SwingUtilities.invokeLater(listener::onConnected);
        }
    }

    @Override
    public void onMessage(String message) {
        if (listener == null) return;
        try {
            JsonObject obj = gson.fromJson(message, JsonObject.class);
            String type = obj.has("type") ? obj.get("type").getAsString() : "notifikasi_live";
            JsonObject payload = obj.has("payload") && obj.get("payload").isJsonObject()
                    ? obj.getAsJsonObject("payload")
                    : obj;
            SwingUtilities.invokeLater(() -> listener.onEvent(type, payload));
        } catch (Exception e) {
            JsonObject fallback = new JsonObject();
            fallback.addProperty("pesan", message);
            SwingUtilities.invokeLater(() -> listener.onEvent("notifikasi_live", fallback));
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (listener != null) {
            SwingUtilities.invokeLater(() -> listener.onDisconnected(reason));
        }
    }

    @Override
    public void onError(Exception ex) {
        if (listener != null) {
            SwingUtilities.invokeLater(() -> listener.onError(ex.getMessage()));
        }
    }

    public void sendEvent(String eventType, Object payload) {
        if (!isOpen()) return;
        JsonObject packet = new JsonObject();
        packet.addProperty("type", eventType);
        packet.add("payload", gson.toJsonTree(payload));
        send(gson.toJson(packet));
    }
}