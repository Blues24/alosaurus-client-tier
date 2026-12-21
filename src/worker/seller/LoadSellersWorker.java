package worker.seller;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.SellerApiClient;
import model.PageResult;
import model.Seller;
import worker.AbstractProgressWorker;

public class LoadSellersWorker extends AbstractProgressWorker<PageResult<Seller>> {
    private final SellerApiClient apiClient;
    private final String search;
    private final String status;
    private final int page;
    private final int limit;

    public LoadSellersWorker(Component parent, JProgressBar progressBar, SellerApiClient apiClient,
                             String search, String status, int page, int limit,
                             Consumer<PageResult<Seller>> onSuccess) {
        super(parent, progressBar, "Memuat data seller...", "Data seller siap", onSuccess);
        this.apiClient = apiClient;
        this.search = search;
        this.status = status;
        this.page = page;
        this.limit = limit;
    }

    @Override
    protected PageResult<Seller> doInBackground() throws Exception {
        return apiClient.findPaginated(search, status, page, limit);
    }
}
