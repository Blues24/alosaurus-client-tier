package controller;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import api.KurasiApiClient;
import api.RealtimeEventListener;
import model.Item;
import model.JalurPenjualan;
import model.KurasiFilter;
import model.KurasiLot;
import model.PaginationMeta;
import model.Seller;
import view.MainFrame;
import view.dialog.KurasiLotDialog;
import view.panel.KurasiLotPanel;
import worker.kurasi.DeleteKurasiWorker;
import worker.kurasi.LoadKurasiWorker;
import worker.kurasi.SaveKurasiWorker;

public class KurasiLotController implements RealtimeEventListener {
    private final MainFrame mainFrame;
    private final KurasiLotPanel panel;
    private final KurasiApiClient kurasiApiClient;

    private final KurasiFilter filter = new KurasiFilter();
    private int totalPages = 1;
    private boolean suppressFilterEvents = false;
    private LoadKurasiWorker activeLoadWorker;
    private final Timer searchTimer;

    private List<JalurPenjualan> jalurList = new ArrayList<>();
    private List<Seller> sellerLookup = new ArrayList<>();
    private List<Item> itemLookup = new ArrayList<>();
    private final NumberFormat intFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));

    public KurasiLotController(MainFrame mainFrame, KurasiApiClient kurasiApiClient) {
        this.mainFrame = mainFrame;
        this.panel = mainFrame.getKurasiLotPanel();
        this.kurasiApiClient = kurasiApiClient;

        this.searchTimer = new Timer(300, e -> {
            filter.setPage(1);
            loadQueue();
        });
        this.searchTimer.setRepeats(false);

        setupListeners();
    }

    public void updateLookupData(List<JalurPenjualan> jalurList, List<Seller> sellers, List<Item> items) {
        this.jalurList = jalurList != null ? jalurList : new ArrayList<>();
        this.sellerLookup = sellers != null ? sellers : new ArrayList<>();
        this.itemLookup = items != null ? items : new ArrayList<>();

        suppressFilterEvents = true;
        try {
            panel.getJalurFilter().removeAllItems();
            panel.getJalurFilter().addItem(new JalurPenjualan(0, "-- Semua Jalur --"));
            this.jalurList.forEach(panel.getJalurFilter()::addItem);
        } finally {
            suppressFilterEvents = false;
        }
    }

    private void setupListeners() {
        panel.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onSearchChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { onSearchChanged(); }
        });
        panel.getJalurFilter().addActionListener(e -> onFilterChanged());
        panel.getKurasiFilter().addActionListener(e -> onFilterChanged());
        panel.getLotFilter().addActionListener(e -> onFilterChanged());

        panel.getRefreshButton().addActionListener(e -> loadQueue());
        panel.getAddButton().addActionListener(e -> openKurasiDialog(null));
        panel.getProsesKurasiButton().addActionListener(e -> editSelected());
        panel.getDeleteButton().addActionListener(e -> deleteSelected());

        panel.getTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelected();
                }
            }
        });

        panel.getFirstBtn().addActionListener(e -> goToPage(1));
        panel.getPrevBtn().addActionListener(e -> goToPage(filter.getPage() - 1));
        panel.getNextBtn().addActionListener(e -> goToPage(filter.getPage() + 1));
        panel.getLastBtn().addActionListener(e -> goToPage(totalPages));
    }

    private void onSearchChanged() {
        if (suppressFilterEvents) return;
        filter.setSearch(panel.getSearchField().getText());
        searchTimer.restart();
    }

    private void onFilterChanged() {
        if (suppressFilterEvents) return;
        JalurPenjualan j = (JalurPenjualan) panel.getJalurFilter().getSelectedItem();
        String kurasi = (String) panel.getKurasiFilter().getSelectedItem();
        String lot = (String) panel.getLotFilter().getSelectedItem();

        filter.setIdJalurPenjualan(j != null && j.getIdJalurPenjualan() > 0 ? j.getIdJalurPenjualan() : null);
        filter.setStatusKurasi(kurasi != null && !"ALL".equals(kurasi) ? kurasi : null);
        filter.setStatusLot(lot != null && !"ALL".equals(lot) ? lot : null);
        filter.setPage(1);
        loadQueue();
    }

    private void goToPage(int target) {
        int clamped = Math.max(1, Math.min(totalPages, target));
        if (clamped != filter.getPage()) {
            filter.setPage(clamped);
            loadQueue();
        }
    }

    public void loadQueue() {
        if (activeLoadWorker != null && !activeLoadWorker.isDone()) {
            activeLoadWorker.cancel(true);
        }
        activeLoadWorker = new LoadKurasiWorker(mainFrame, mainFrame.getGlobalProgressBar(), kurasiApiClient, filter, result -> {
            panel.getTableModel().setRows(result.getItems());
            PaginationMeta meta = result.getPagination();
            if (meta != null) {
                totalPages = Math.max(1, meta.getTotalPages());
                panel.getPageInfoLabel().setText("Halaman " + meta.getPage() + " / " + intFormat.format(totalPages));
                panel.getTotalLabel().setText(intFormat.format(meta.getTotalRecords()) + " Lot");
                panel.getFirstBtn().setEnabled(meta.getPage() > 1);
                panel.getPrevBtn().setEnabled(meta.getPage() > 1);
                panel.getNextBtn().setEnabled(meta.getPage() < totalPages);
                panel.getLastBtn().setEnabled(meta.getPage() < totalPages);
            }
        });
        activeLoadWorker.execute();
    }

    private void editSelected() {
        int row = panel.getTable().getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(mainFrame, "Pilih data kurasi lot pada tabel terlebih dahulu.");
            return;
        }
        openKurasiDialog(panel.getTableModel().getRowAt(row));
    }

    private void openKurasiDialog(KurasiLot toEdit) {
        if (jalurList.isEmpty() || sellerLookup.isEmpty() || itemLookup.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                    "Master Jalur, Seller, atau Item belum termuat. Pastikan API PHP & MySQL aktif.",
                    "Perhatian", JOptionPane.WARNING_MESSAGE);
            return;
        }

        KurasiLotDialog dialog = new KurasiLotDialog(mainFrame, toEdit, sellerLookup, itemLookup, jalurList);
        dialog.getSaveButton().addActionListener(e -> {
            KurasiLot validated = dialog.buildValidated();
            if (validated == null) return;

            boolean isEdit = toEdit != null;
            new SaveKurasiWorker(dialog, mainFrame.getGlobalProgressBar(), kurasiApiClient, validated, isEdit, saved -> {
                dialog.dispose();
                loadQueue();
            }).execute();
        });
        dialog.setVisible(true);
    }

    private void deleteSelected() {
        int row = panel.getTable().getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(mainFrame, "Pilih data kurasi lot yang ingin dihapus.");
            return;
        }
        KurasiLot selected = panel.getTableModel().getRowAt(row);
        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "Hapus kurasi lot #" + selected.getIdKurasiLot() + " (" + selected.getKodeItem() + ")?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new DeleteKurasiWorker(mainFrame, mainFrame.getGlobalProgressBar(), kurasiApiClient,
                    selected.getIdKurasiLot(), unused -> loadQueue()).execute();
        }
    }

    @Override
    public void onRealtimeEvent(String eventName, String rawJsonMessage) {
        if ("lot_status_changed".equals(eventName) || "item_updated".equals(eventName) || "referensi_updated".equals(eventName)) {
            loadQueue();
        }
    }
}
