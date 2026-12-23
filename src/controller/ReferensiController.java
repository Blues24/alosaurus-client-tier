package controller;

import java.util.Map;
import java.util.function.Consumer;

import javax.swing.JOptionPane;

import api.ItemApiClient;
import api.RealtimeEventListener;
import api.ReferensiApiClient;
import api.SellerApiClient;
import model.GamePlatform;
import model.JalurPenjualan;
import model.KategoriItem;
import model.RarityItem;
import view.MainFrame;
import view.dialog.ReferensiDialog;
import view.panel.MasterReferensiPanel;
import worker.referensi.DeleteReferensiWorker;
import worker.referensi.LoadAllReferensiWorker;
import worker.referensi.LoadAllReferensiWorker.ReferensiBundle;
import worker.referensi.SaveReferensiWorker;

public class ReferensiController implements RealtimeEventListener {
    private final MainFrame mainFrame;
    private final MasterReferensiPanel panel;
    private final ReferensiApiClient refClient;
    private final SellerApiClient sellerClient;
    private final ItemApiClient itemClient;
    private Consumer<ReferensiBundle> onBundleLoaded;

    public ReferensiController(MainFrame mainFrame, ReferensiApiClient refClient,
                               SellerApiClient sellerClient, ItemApiClient itemClient) {
        this.mainFrame = mainFrame;
        this.panel = mainFrame.getMasterReferensiPanel();
        this.refClient = refClient;
        this.sellerClient = sellerClient;
        this.itemClient = itemClient;
        setupListeners();
    }

    public void setOnBundleLoaded(Consumer<ReferensiBundle> onBundleLoaded) {
        this.onBundleLoaded = onBundleLoaded;
    }

    private void setupListeners() {
        panel.getRefreshButton().addActionListener(e -> loadAll());
        panel.getAddButton().addActionListener(e -> openDialog(false));
        panel.getEditButton().addActionListener(e -> openDialog(true));
        panel.getDeleteButton().addActionListener(e -> deleteSelected());
    }

    public void loadAll() {
        new LoadAllReferensiWorker(mainFrame, mainFrame.getGlobalProgressBar(), refClient, sellerClient, itemClient, bundle -> {
            panel.getKategoriModel().setRows(bundle.kategoriList);
            panel.getPlatformModel().setRows(bundle.platformList);
            panel.getRarityModel().setRows(bundle.rarityList);
            panel.getJalurModel().setRows(bundle.jalurList);
            panel.refreshSummaryCards(bundle.kategoriList, bundle.platformList, bundle.rarityList, bundle.jalurList);
            mainFrame.setMysqlConnected(true);
            if (onBundleLoaded != null) {
                onBundleLoaded.accept(bundle);
            }
        }, err -> mainFrame.setMysqlConnected(false)).execute();
    }

    private void openDialog(boolean isEdit) {
        String type = panel.getActiveType();
        Integer editId = null;
        String currentNama = null;

        if (isEdit) {
            switch (type) {
                case "kategori" -> {
                    int row = panel.getKategoriTable().getSelectedRow();
                    if (row < 0) { warnSelect(); return; }
                    KategoriItem k = panel.getKategoriModel().getRowAt(row);
                    editId = k.getIdKategori();
                    currentNama = k.getNamaKategori();
                }
                case "platform" -> {
                    int row = panel.getPlatformTable().getSelectedRow();
                    if (row < 0) { warnSelect(); return; }
                    GamePlatform p = panel.getPlatformModel().getRowAt(row);
                    editId = p.getIdPlatform();
                    currentNama = p.getNamaPlatform();
                }
                case "rarity" -> {
                    int row = panel.getRarityTable().getSelectedRow();
                    if (row < 0) { warnSelect(); return; }
                    RarityItem r = panel.getRarityModel().getRowAt(row);
                    editId = r.getIdRarity();
                    currentNama = r.getNamaRarity();
                }
                case "jalur" -> {
                    int row = panel.getJalurTable().getSelectedRow();
                    if (row < 0) { warnSelect(); return; }
                    JalurPenjualan j = panel.getJalurModel().getRowAt(row);
                    editId = j.getIdJalurPenjualan();
                    currentNama = j.getNamaJalur();
                }
            }
        }

        String title = (isEdit ? "Edit " : "Tambah ") + type.toUpperCase();
        ReferensiDialog dialog = new ReferensiDialog(mainFrame, type, title, editId, currentNama);
        dialog.getSaveButton().addActionListener(e -> {
            Map<String, Object> payload = dialog.buildValidatedPayload();
            if (payload == null) return;
            new SaveReferensiWorker(dialog, mainFrame.getGlobalProgressBar(), refClient, type, dialog.getEditId(), payload, unused -> {
                dialog.dispose();
                loadAll();
            }).execute();
        });
        dialog.setVisible(true);
    }

    private void deleteSelected() {
        String type = panel.getActiveType();
        Integer targetId = switch (type) {
            case "kategori" -> {
                int r = panel.getKategoriTable().getSelectedRow();
                yield r >= 0 ? panel.getKategoriModel().getRowAt(r).getIdKategori() : null;
            }
            case "platform" -> {
                int r = panel.getPlatformTable().getSelectedRow();
                yield r >= 0 ? panel.getPlatformModel().getRowAt(r).getIdPlatform() : null;
            }
            case "rarity" -> {
                int r = panel.getRarityTable().getSelectedRow();
                yield r >= 0 ? panel.getRarityModel().getRowAt(r).getIdRarity() : null;
            }
            case "jalur" -> {
                int r = panel.getJalurTable().getSelectedRow();
                yield r >= 0 ? panel.getJalurModel().getRowAt(r).getIdJalurPenjualan() : null;
            }
            default -> null;
        };

        if (targetId == null) {
            warnSelect();
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "Hapus data referensi ID #" + targetId + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new DeleteReferensiWorker(mainFrame, mainFrame.getGlobalProgressBar(), refClient, type, targetId, unused -> loadAll()).execute();
        }
    }

    private void warnSelect() {
        JOptionPane.showMessageDialog(mainFrame, "Pilih baris data terlebih dahulu.");
    }

    @Override
    public void onRealtimeEvent(String eventName, String rawJsonMessage) {
        if ("referensi_updated".equals(eventName)) {
            loadAll();
        }
    }
}
