package api;

import java.net.URI;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

public class WebSocketClientHandler extends WebSocketClient {
    public static final int DEFAULT_MAX_RETRIES = 5;
    private static final long INITIAL_RETRY_DELAY_MS = 5000L;
    private static final long MAX_RETRY_DELAY_MS = 30000L;

    private final Consumer<String> messageHandler;
    private final Consumer<Boolean> connectionStateHandler;
    private final Consumer<String> errorHandler;
    private final int maxRetries;
    private final ScheduledExecutorService reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ws-reconnect");
        t.setDaemon(true);
        return t;
    });
    private final AtomicInteger retryCount = new AtomicInteger(0);
    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);
    private volatile ScheduledFuture<?> pendingReconnect;
    private volatile boolean shuttingDown = false;

    public WebSocketClientHandler(URI serverUri, Consumer<String> messageHandler, Consumer<Boolean> connectionStateHandler) {
        this(serverUri, messageHandler, connectionStateHandler, DEFAULT_MAX_RETRIES, null);
    }

    public WebSocketClientHandler(URI serverUri, Consumer<String> messageHandler,
                                  Consumer<Boolean> connectionStateHandler, int maxRetries) {
        this(serverUri, messageHandler, connectionStateHandler, maxRetries, null);
    }

    public WebSocketClientHandler(URI serverUri, Consumer<String> messageHandler,
                                  Consumer<Boolean> connectionStateHandler, int maxRetries,
                                  Consumer<String> errorHandler) {
        super(serverUri);
        this.messageHandler = messageHandler;
        this.connectionStateHandler = connectionStateHandler;
        this.errorHandler = errorHandler;
        this.maxRetries = Math.max(0, maxRetries);
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        retryCount.set(0);
        reconnectScheduled.set(false);
        ScheduledFuture<?> pending = pendingReconnect;
        if (pending != null) {
            pending.cancel(false);
            pendingReconnect = null;
        }
        System.out.println("[WS] Connected to ALOSAURUS Realtime Server (" + getURI() + ")");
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
        String detail = (reason != null && !reason.isBlank()) ? reason : "code=" + code;
        System.out.println("[WS] Closed (" + getURI() + "): " + detail);
        if (connectionStateHandler != null) {
            connectionStateHandler.accept(false);
        }
        if (shuttingDown || maxRetries == 0 || reconnectExecutor.isShutdown()) {
            return;
        }
        if (!reconnectScheduled.compareAndSet(false, true)) {
            return;
        }
        int attempt = retryCount.incrementAndGet();
        if (attempt > maxRetries) {
            reconnectScheduled.set(false);
            System.err.println("[WS] Gagal terhubung ke " + getURI() + " setelah " + maxRetries
                    + " percobaan. Reconnect otomatis dihentikan.");
            return;
        }
        long delayMs = Math.min(MAX_RETRY_DELAY_MS, INITIAL_RETRY_DELAY_MS * (1L << Math.min(attempt - 1, 3)));
        try {
            pendingReconnect = reconnectExecutor.schedule(() -> {
                reconnectScheduled.set(false);
                if (!shuttingDown && !isOpen()) {
                    try {
                        reconnect();
                    } catch (Exception ex) {
                        System.err.println("[WS] Gagal reconnect (" + attempt + "/" + maxRetries + "): " + ex.getMessage());
                    }
                }
            }, delayMs, TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            reconnectScheduled.set(false);
        }
    }

    @Override
    public void onError(Exception ex) {
        String msg = ex != null ? ex.getMessage() : "Unknown WebSocket error";
        System.err.println("[WS] Error (" + getURI() + "): " + msg);
        if (errorHandler != null) {
            errorHandler.accept(msg);
        } else if (connectionStateHandler != null) {
            connectionStateHandler.accept(false);
        }
    }

    public void shutdown() {
        shuttingDown = true;
        ScheduledFuture<?> pending = pendingReconnect;
        if (pending != null) {
            pending.cancel(true);
            pendingReconnect = null;
        }
        reconnectExecutor.shutdownNow();
        try {
            close();
        } catch (Exception ignored) {
        }
    }
}
