package worker.kurasi;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.KurasiApiClient;
import model.KurasiFilter;
import model.KurasiLot;
import model.PageResult;
import worker.AbstractProgressWorker;

public class LoadKurasiWorker extends AbstractProgressWorker<PageResult<KurasiLot>> {
    private final KurasiApiClient apiClient;
    private final KurasiFilter filter;

    public LoadKurasiWorker(Component parent, JProgressBar progressBar, KurasiApiClient apiClient,
                            KurasiFilter filter, Consumer<PageResult<KurasiLot>> onSuccess) {
        super(parent, progressBar, "Memuat data kurasi lot...", "Data kurasi siap", onSuccess);
        this.apiClient = apiClient;
        this.filter = filter;
    }

    @Override
    protected PageResult<KurasiLot> doInBackground() throws Exception {
        return apiClient.findPaginated(filter);
    }
}
