package worker.kurasi;

import java.awt.Component;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.KurasiApiClient;
import model.KurasiLot;
import worker.AbstractProgressWorker;

public class SaveKurasiWorker extends AbstractProgressWorker<KurasiLot> {
    private final KurasiApiClient apiClient;
    private final KurasiLot kurasiLot;
    private final boolean isEdit;

    public SaveKurasiWorker(Component parent, JProgressBar progressBar, KurasiApiClient apiClient,
                            KurasiLot kurasiLot, boolean isEdit, Consumer<KurasiLot> onSuccess) {
        super(parent, progressBar,
                isEdit ? "Memperbarui kurasi lot..." : "Menambahkan kurasi lot...",
                "Kurasi lot tersimpan",
                onSuccess);
        this.apiClient = apiClient;
        this.kurasiLot = kurasiLot;
        this.isEdit = isEdit;
    }

    @Override
    protected KurasiLot doInBackground() throws Exception {
        return isEdit ? apiClient.update(kurasiLot) : apiClient.create(kurasiLot);
    }
}
