package worker.kurasi;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.KurasiApiClient;
import worker.AbstractProgressWorker;

public class DeleteKurasiWorker extends AbstractProgressWorker<Void> {
    private final KurasiApiClient apiClient;
    private final long idKurasiLot;

    public DeleteKurasiWorker(Component parent, JProgressBar progressBar, KurasiApiClient apiClient,
                              long idKurasiLot, Consumer<Void> onSuccess) {
        super(parent, progressBar, "Menghapus kurasi lot...", "Kurasi lot dihapus", onSuccess);
        this.apiClient = apiClient;
        this.idKurasiLot = idKurasiLot;
    }

    @Override
    protected Void doInBackground() throws Exception {
        apiClient.delete(idKurasiLot);
        return null;
    }
}
