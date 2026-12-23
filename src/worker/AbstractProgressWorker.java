package worker;

import java.awt.Component;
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

public abstract class AbstractProgressWorker<T> extends SwingWorker<T, Void> {
    private static final Map<JProgressBar, AtomicInteger> IN_FLIGHT_COUNTERS = new WeakHashMap<>();

    private final Component parent;
    private final JProgressBar progressBar;
    private final String successStatus;
    private final Consumer<T> onSuccess;
    private final Consumer<Throwable> onError;
    private final AtomicBoolean progressAcquired = new AtomicBoolean(false);
    private final AtomicBoolean progressReleased = new AtomicBoolean(false);

    protected AbstractProgressWorker(Component parent, JProgressBar progressBar,
                                     String loadingStatus, String successStatus, Consumer<T> onSuccess) {
        this(parent, progressBar, loadingStatus, successStatus, onSuccess, null);
    }

    protected AbstractProgressWorker(Component parent, JProgressBar progressBar,
                                     String loadingStatus, String successStatus,
                                     Consumer<T> onSuccess, Consumer<Throwable> onError) {
        this.parent = parent;
        this.progressBar = progressBar;
        this.successStatus = successStatus;
        this.onSuccess = onSuccess;
        this.onError = onError;
        acquireProgress(loadingStatus);
    }

    private void acquireProgress(String loadingStatus) {
        if (progressBar == null || !progressAcquired.compareAndSet(false, true)) return;
        Runnable start = () -> {
            synchronized (IN_FLIGHT_COUNTERS) {
                IN_FLIGHT_COUNTERS.computeIfAbsent(progressBar, k -> new AtomicInteger(0)).incrementAndGet();
            }
            progressBar.setIndeterminate(true);
            progressBar.setString(loadingStatus);
        };
        if (SwingUtilities.isEventDispatchThread()) start.run();
        else SwingUtilities.invokeLater(start);
    }

    private void releaseProgress(String statusText) {
        if (progressBar == null || !progressAcquired.get() || !progressReleased.compareAndSet(false, true)) return;
        int remaining;
        synchronized (IN_FLIGHT_COUNTERS) {
            AtomicInteger counter = IN_FLIGHT_COUNTERS.get(progressBar);
            remaining = counter != null ? Math.max(0, counter.decrementAndGet()) : 0;
        }
        if (remaining == 0) {
            progressBar.setIndeterminate(false);
            if (statusText != null) progressBar.setString(statusText);
        }
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            releaseProgress("Dibatalkan");
            return;
        }
        try {
            T result = get();
            releaseProgress(successStatus);
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (CancellationException ignored) {
            releaseProgress("Dibatalkan");
        } catch (Exception e) {
            releaseProgress("Terjadi kesalahan");
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (onError != null) {
                onError.accept(cause);
            }
            String msg = cause.getMessage();
            JOptionPane.showMessageDialog(parent, "Operasi gagal:\n" + msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
