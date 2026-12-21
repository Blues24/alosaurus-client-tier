package worker.referensi;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ReferensiApiClient;
import worker.AbstractProgressWorker;

public class DeleteReferensiWorker extends AbstractProgressWorker<Void> {
    private final ReferensiApiClient apiClient;
    private final String type;
    private final int id;

    public DeleteReferensiWorker(Component parent, JProgressBar progressBar, ReferensiApiClient apiClient,
                                 String type, int id, Consumer<Void> onSuccess) {
        super(parent, progressBar, "Menghapus master referensi...", "Referensi dihapus", onSuccess);
        this.apiClient = apiClient;
        this.type = type;
        this.id = id;
    }

    @Override
    protected Void doInBackground() throws Exception {
        apiClient.deleteReferensi(type, id);
        return null;
    }
}
