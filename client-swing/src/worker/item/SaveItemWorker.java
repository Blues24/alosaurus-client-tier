package worker.item;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ItemApiClient;
import model.Item;
import worker.AbstractProgressWorker;

public class SaveItemWorker extends AbstractProgressWorker<Item> {
    private final ItemApiClient apiClient;
    private final Item item;
    private final boolean isEdit;

    public SaveItemWorker(Component parent, JProgressBar progressBar, ItemApiClient apiClient,
                          Item item, boolean isEdit, Consumer<Item> onSuccess) {
        super(parent, progressBar,
                isEdit ? "Memperbarui item..." : "Menyimpan item baru...",
                "Item tersimpan",
                onSuccess);
        this.apiClient = apiClient;
        this.item = item;
        this.isEdit = isEdit;
    }

    @Override
    protected Item doInBackground() throws Exception {
        return isEdit ? apiClient.update(item) : apiClient.create(item);
    }
}
