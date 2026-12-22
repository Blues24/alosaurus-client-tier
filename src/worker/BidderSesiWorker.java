package worker;

import java.awt.Component;
import java.net.ConnectException;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import api.Modul34ApiClient.ApiException;
import config.Modul34Config;

/**
 * Base SwingWorker anti-freeze untuk Modul 3 & Modul 4.
 * Menjaga shared JProgressBar menggunakan counter in-flight agar worker paralel atau
 * worker yang dibatalkan tidak mematikan indikator loading milik worker lain.
 */
public class BidderSesiWorker<T> extends SwingWorker<T, Void> {
    @FunctionalInterface
    public interface AsyncTask<R> {
        R execute() throws Exception;
    }

    private static final Map<JProgressBar, AtomicInteger> IN_FLIGHT_COUNTERS = new WeakHashMap<>();
    private static final Map<Component, Runnable> UNAUTHORIZED_HANDLERS = new WeakHashMap<>();

    private final Component parent;
    private final JProgressBar progressBar;
    private final String successMessage;
    private final AsyncTask<T> task;
    private final Consumer<T> onSuccess;
    private final Consumer<Throwable> onError;
    private final Runnable onFinished;
    private final AtomicBoolean progressReleased = new AtomicBoolean(false);

    public BidderSesiWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                            String successMessage, AsyncTask<T> task, Consumer<T> onSuccess) {
        this(parent, progressBar, loadingMessage, successMessage, task, onSuccess, null, null);
    }

    public BidderSesiWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                            String successMessage, AsyncTask<T> task, Consumer<T> onSuccess,
                            Consumer<Throwable> onError) {
        this(parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, null);
    }

    public BidderSesiWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                            String successMessage, AsyncTask<T> task, Consumer<T> onSuccess,
                            Consumer<Throwable> onError, Runnable onFinished) {
        this.parent = parent;
        this.progressBar = progressBar;
        this.successMessage = successMessage;
        this.task = task;
        this.onSuccess = onSuccess;
        this.onError = onError;
        this.onFinished = onFinished;

        acquireProgress(loadingMessage != null ? loadingMessage : "Memuat data...");
    }

    /** Mendaftarkan handler 401 (sesi berakhir) per panel agar tidak saling menimpa. */
    public static void registerUnauthorizedHandler(Component component, Runnable handler) {
        if (component == null) return;
        synchronized (UNAUTHORIZED_HANDLERS) {
            if (handler == null) {
                UNAUTHORIZED_HANDLERS.remove(component);
            } else {
                UNAUTHORIZED_HANDLERS.put(component, handler);
            }
        }
    }

    public static <R> BidderSesiWorker<R> run(Component parent, JProgressBar progressBar,
                                              String loadingMessage, String successMessage,
                                              AsyncTask<R> task, Consumer<R> onSuccess) {
        return run(parent, progressBar, loadingMessage, successMessage, task, onSuccess, null, null);
    }

    public static <R> BidderSesiWorker<R> run(Component parent, JProgressBar progressBar,
                                              String loadingMessage, String successMessage,
                                              AsyncTask<R> task, Consumer<R> onSuccess,
                                              Consumer<Throwable> onError) {
        return run(parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, null);
    }

    public static <R> BidderSesiWorker<R> run(Component parent, JProgressBar progressBar,
                                              String loadingMessage, String successMessage,
                                              AsyncTask<R> task, Consumer<R> onSuccess,
                                              Consumer<Throwable> onError, Runnable onFinished) {
        BidderSesiWorker<R> worker = new BidderSesiWorker<>(
                parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, onFinished);
        worker.execute();
        return worker;
    }

    private void acquireProgress(String loadingMessage) {
        if (progressBar == null) return;
        Runnable startUi = () -> {
            int active;
            synchronized (IN_FLIGHT_COUNTERS) {
                active = IN_FLIGHT_COUNTERS.computeIfAbsent(progressBar, k -> new AtomicInteger(0))
                        .incrementAndGet();
            }
            if (active > 0) {
                progressBar.setIndeterminate(true);
                progressBar.setString(loadingMessage);
                progressBar.setVisible(true);
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            startUi.run();
        } else {
            SwingUtilities.invokeLater(startUi);
        }
    }

    private void releaseProgress(String idleStatus) {
        if (progressBar == null || !progressReleased.compareAndSet(false, true)) {
            return;
        }
        int remaining;
        synchronized (IN_FLIGHT_COUNTERS) {
            AtomicInteger counter = IN_FLIGHT_COUNTERS.get(progressBar);
            remaining = counter != null ? Math.max(0, counter.decrementAndGet()) : 0;
        }
        if (remaining == 0) {
            progressBar.setIndeterminate(false);
            if (idleStatus != null) {
                progressBar.setString(idleStatus);
            }
        }
    }

    @Override
    protected T doInBackground() throws Exception {
        return task.execute();
    }

    @Override
    protected void done() {
        try {
            if (isCancelled()) {
                releaseProgress(null);
                return;
            }
            T result = get();
            releaseProgress(successMessage);
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (CancellationException ignored) {
            releaseProgress(null);
        } catch (Exception ex) {
            Throwable root = ex.getCause() != null ? ex.getCause() : ex;
            releaseProgress("Gagal memuat data");
            if (root instanceof ApiException apiEx && apiEx.getStatusCode() == 401) {
                notifyUnauthorized(parent);
            }
            if (onError != null) {
                onError.accept(root);
            } else {
                showIndonesianErrorDialog(parent, root);
            }
        } finally {
            if (onFinished != null) {
                onFinished.run();
            }
        }
    }

    private static void notifyUnauthorized(Component parent) {
        if (parent == null) return;
        Runnable handler;
        synchronized (UNAUTHORIZED_HANDLERS) {
            handler = UNAUTHORIZED_HANDLERS.get(parent);
        }
        if (handler != null) {
            handler.run();
        }
    }

    private static boolean hasConnectException(Throwable error) {
        Throwable cursor = error;
        int depth = 0;
        while (cursor != null && depth < 12) {
            if (cursor instanceof ConnectException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null && (msg.contains("Connection refused") || msg.contains("ConnectException"))) {
                return true;
            }
            cursor = cursor.getCause();
            depth++;
        }
        return false;
    }

    public static void showIndonesianErrorDialog(Component parent, Throwable error) {
        if (error instanceof ApiException apiEx) {
            int msgType = switch (apiEx.getStatusCode()) {
                case 400, 401, 402, 403, 404, 409, 422 -> JOptionPane.WARNING_MESSAGE;
                default -> JOptionPane.ERROR_MESSAGE;
            };
            JOptionPane.showMessageDialog(parent, apiEx.getMessage(), apiEx.getDialogTitle(), msgType);
            return;
        }
        if (hasConnectException(error)) {
            JOptionPane.showMessageDialog(parent,
                    "Tidak dapat terhubung ke backend Go (" + Modul34Config.API_BASE_URL + ").\n"
                            + "Pastikan server alosaurus-backend-go sedang berjalan.",
                    "Gagal Terhubung", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String raw = error != null && error.getMessage() != null ? error.getMessage() : "Kesalahan tidak diketahui";
        JOptionPane.showMessageDialog(parent, raw, "Gagal Terhubung", JOptionPane.ERROR_MESSAGE);
    }
}
