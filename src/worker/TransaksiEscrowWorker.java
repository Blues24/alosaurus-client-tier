package worker;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

/**
 * SwingWorker anti-freeze khusus Modul 4 (Pajak, Metode Pembayaran, Settlement & Escrow 500k rows).
 * Mewarisi logika counter progress bar, pembatalan aman, dan penanganan 401 dari {@link BidderSesiWorker}.
 */
public class TransaksiEscrowWorker<T> extends BidderSesiWorker<T> {
    public TransaksiEscrowWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                                 String successMessage, AsyncTask<T> task, Consumer<T> onSuccess) {
        super(parent, progressBar, loadingMessage, successMessage, task, onSuccess, null, null);
    }

    public TransaksiEscrowWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                                 String successMessage, AsyncTask<T> task, Consumer<T> onSuccess,
                                 Consumer<Throwable> onError) {
        super(parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, null);
    }

    public TransaksiEscrowWorker(Component parent, JProgressBar progressBar, String loadingMessage,
                                 String successMessage, AsyncTask<T> task, Consumer<T> onSuccess,
                                 Consumer<Throwable> onError, Runnable onFinished) {
        super(parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, onFinished);
    }

    public static <R> TransaksiEscrowWorker<R> run(Component parent, JProgressBar progressBar,
                                                   String loadingMessage, String successMessage,
                                                   AsyncTask<R> task, Consumer<R> onSuccess) {
        return run(parent, progressBar, loadingMessage, successMessage, task, onSuccess, null, null);
    }

    public static <R> TransaksiEscrowWorker<R> run(Component parent, JProgressBar progressBar,
                                                   String loadingMessage, String successMessage,
                                                   AsyncTask<R> task, Consumer<R> onSuccess,
                                                   Consumer<Throwable> onError) {
        return run(parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, null);
    }

    public static <R> TransaksiEscrowWorker<R> run(Component parent, JProgressBar progressBar,
                                                   String loadingMessage, String successMessage,
                                                   AsyncTask<R> task, Consumer<R> onSuccess,
                                                   Consumer<Throwable> onError, Runnable onFinished) {
        TransaksiEscrowWorker<R> worker = new TransaksiEscrowWorker<>(
                parent, progressBar, loadingMessage, successMessage, task, onSuccess, onError, onFinished);
        worker.execute();
        return worker;
    }
}
