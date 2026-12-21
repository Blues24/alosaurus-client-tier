package worker.item;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ItemApiClient;
import worker.AbstractProgressWorker;

public class DeleteItemWorker extends AbstractProgressWorker<Void> {
    private final ItemApiClient apiClient;
    private final long itemId;

    public DeleteItemWorker(Component parent, JProgressBar progressBar, ItemApiClient apiClient,
                            long itemId, Consumer<Void> onSuccess) {
        super(parent, progressBar, "Menghapus item...", "Item dihapus", onSuccess);
        this.apiClient = apiClient;
        this.itemId = itemId;
    }

    @Override
    protected Void doInBackground() throws Exception {
        apiClient.delete(itemId);
        return null;
    }
}
