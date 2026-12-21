package worker;

import java.awt.Component;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;

public abstract class AbstractProgressWorker<T> extends SwingWorker<T, Void> {
    private final Component parent;
    private final JProgressBar progressBar;
    private final String successStatus;
    private final Consumer<T> onSuccess;

    protected AbstractProgressWorker(Component parent, JProgressBar progressBar,
                                     String loadingStatus, String successStatus, Consumer<T> onSuccess) {
        this.parent = parent;
        this.progressBar = progressBar;
        this.successStatus = successStatus;
        this.onSuccess = onSuccess;
        if (progressBar != null) {
            progressBar.setIndeterminate(true);
            progressBar.setString(loadingStatus);
        }
    }

    @Override
    protected void done() {
        if (progressBar != null) {
            progressBar.setIndeterminate(false);
        }
        if (isCancelled()) {
            return;
        }
        try {
            T result = get();
            if (progressBar != null && successStatus != null) {
                progressBar.setString(successStatus);
            }
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (CancellationException ignored) {
            // Dibatalkan karena query pencarian/filter terbaru dijalankan
        } catch (Exception e) {
            if (progressBar != null) {
                progressBar.setString("Terjadi kesalahan");
            }
            String msg = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            JOptionPane.showMessageDialog(parent, "Operasi gagal:\n" + msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
