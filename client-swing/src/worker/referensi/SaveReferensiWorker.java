package worker.referensi;

import java.awt.Component;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ReferensiApiClient;
import worker.AbstractProgressWorker;

public class SaveReferensiWorker extends AbstractProgressWorker<Void> {
    private final ReferensiApiClient apiClient;
    private final String type;
    private final Integer editId;
    private final Map<String, Object> payload;

    public SaveReferensiWorker(Component parent, JProgressBar progressBar, ReferensiApiClient apiClient,
                               String type, Integer editId, Map<String, Object> payload,
                               Consumer<Void> onSuccess) {
        super(parent, progressBar, "Menyimpan master referensi...", "Referensi tersimpan", onSuccess);
        this.apiClient = apiClient;
        this.type = type;
        this.editId = editId;
        this.payload = payload;
    }

    @Override
    protected Void doInBackground() throws Exception {
        if (editId == null) {
            apiClient.createReferensi(type, payload);
        } else {
            apiClient.updateReferensi(type, editId, payload);
        }
        return null;
    }
}
