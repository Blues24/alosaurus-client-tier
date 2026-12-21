package worker.item;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ItemApiClient;
import model.Item;
import model.ItemFilter;
import model.PageResult;
import worker.AbstractProgressWorker;

public class LoadItemsWorker extends AbstractProgressWorker<PageResult<Item>> {
    private final ItemApiClient apiClient;
    private final ItemFilter filter;

    public LoadItemsWorker(Component parent, JProgressBar progressBar, ItemApiClient apiClient,
                           ItemFilter filter, Consumer<PageResult<Item>> onSuccess) {
        super(parent, progressBar, "Memuat katalog item (500k ready)...", "Katalog item siap", onSuccess);
        this.apiClient = apiClient;
        this.filter = filter;
    }

    @Override
    protected PageResult<Item> doInBackground() throws Exception {
        return apiClient.findPaginated(filter);
    }
}
