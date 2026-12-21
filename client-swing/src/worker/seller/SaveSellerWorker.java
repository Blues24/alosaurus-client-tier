package worker.seller;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.SellerApiClient;
import model.Seller;
import worker.AbstractProgressWorker;

public class SaveSellerWorker extends AbstractProgressWorker<Seller> {
    private final SellerApiClient apiClient;
    private final Seller seller;
    private final boolean isEdit;

    public SaveSellerWorker(Component parent, JProgressBar progressBar, SellerApiClient apiClient,
                            Seller seller, boolean isEdit, Consumer<Seller> onSuccess) {
        super(parent, progressBar,
                isEdit ? "Memperbarui seller..." : "Menyimpan seller baru...",
                "Seller tersimpan",
                onSuccess);
        this.apiClient = apiClient;
        this.seller = seller;
        this.isEdit = isEdit;
    }

    @Override
    protected Seller doInBackground() throws Exception {
        return isEdit ? apiClient.update(seller) : apiClient.create(seller);
    }
}
