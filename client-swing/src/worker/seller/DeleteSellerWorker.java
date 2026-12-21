package worker.seller;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.SellerApiClient;
import worker.AbstractProgressWorker;

public class DeleteSellerWorker extends AbstractProgressWorker<Void> {
    private final SellerApiClient apiClient;
    private final int sellerId;

    public DeleteSellerWorker(Component parent, JProgressBar progressBar, SellerApiClient apiClient,
                              int sellerId, Consumer<Void> onSuccess) {
        super(parent, progressBar, "Menghapus seller...", "Seller dihapus", onSuccess);
        this.apiClient = apiClient;
        this.sellerId = sellerId;
    }

    @Override
    protected Void doInBackground() throws Exception {
        apiClient.delete(sellerId);
        return null;
    }
}
