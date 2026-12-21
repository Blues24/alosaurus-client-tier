package api;

import java.net.URI;
import java.util.function.Consumer;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

public class WebSocketClientHandler extends WebSocketClient {
    private final Consumer<String> messageHandler;
    private final Consumer<Boolean> connectionStateHandler;
    private volatile boolean shuttingDown = false;

    public WebSocketClientHandler(URI serverUri, Consumer<String> messageHandler, Consumer<Boolean> connectionStateHandler) {
        super(serverUri);
        this.messageHandler = messageHandler;
        this.connectionStateHandler = connectionStateHandler;
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        System.out.println("[WS] Connected to ALOSAURUS Realtime Server");
        if (connectionStateHandler != null) {
            connectionStateHandler.accept(true);
        }
    }

    @Override
    public void onMessage(String message) {
        if (messageHandler != null) {
            messageHandler.accept(message);
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        System.out.println("[WS] Closed: " + reason);
        if (connectionStateHandler != null) {
            connectionStateHandler.accept(false);
        }
        if (shuttingDown) {
            return;
        }
        new Thread(() -> {
            try {
                Thread.sleep(5000);
                if (!shuttingDown) {
                    reconnect();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "ws-reconnect").start();
    }

    @Override
    public void onError(Exception ex) {
        System.err.println("[WS] Error: " + ex.getMessage());
        if (connectionStateHandler != null) {
            connectionStateHandler.accept(false);
        }
    }

    public void shutdown() {
        shuttingDown = true;
        close();
    }
}
