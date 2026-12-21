package worker;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class LiveDataWorker<T> extends SwingWorker<T, Void> {
    private final Callable<T> task;
    private final Consumer<T> onSuccess;
    private final Consumer<Throwable> onError;

    public LiveDataWorker(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        this.task = task;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected T doInBackground() throws Exception {
        return task.call();
    }

    @Override
    protected void done() {
        try {
            T result = get();
            if (onSuccess != null) {
                onSuccess.accept(result);
            }
        } catch (Exception ex) {
            if (onError != null) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                onError.accept(cause);
            }
        }
    }
}