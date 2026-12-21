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

import api.ItemApiClient;
import api.RealtimeEventListener;
import model.GamePlatform;
import model.Item;
import model.ItemFilter;
import model.KategoriItem;
import model.PaginationMeta;
import model.RarityItem;
import model.Seller;
import view.MainFrame;
import view.dialog.ItemDialog;
import view.panel.ItemCatalogPanel;
import worker.item.DeleteItemWorker;
import worker.item.LoadItemsWorker;
import worker.item.SaveItemWorker;

public class ItemController implements RealtimeEventListener {
    private final MainFrame mainFrame;
    private final ItemCatalogPanel panel;
    private final ItemApiClient itemApiClient;

    private final ItemFilter filter = new ItemFilter();
    private int totalPages = 1;
    private boolean suppressFilterEvents = false;
    private LoadItemsWorker activeLoadWorker;
    private final Timer searchDebounceTimer;

    private List<KategoriItem> kategoriList = new ArrayList<>();
    private List<GamePlatform> platformList = new ArrayList<>();
    private List<RarityItem> rarityList = new ArrayList<>();
    private List<Seller> sellerLookup = new ArrayList<>();

    private Runnable onItemMutated;
    private final NumberFormat intFormat = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));

    public ItemController(MainFrame mainFrame, ItemApiClient itemApiClient) {
        this.mainFrame = mainFrame;
        this.panel = mainFrame.getItemCatalogPanel();
        this.itemApiClient = itemApiClient;

        this.searchDebounceTimer = new Timer(300, e -> {
            filter.setPage(1);
            loadItems();
        });
        this.searchDebounceTimer.setRepeats(false);

        panel.setCardCallbacks(this::openItemDialog, this::deleteItem);
        setupListeners();
    }

    public void setOnItemMutated(Runnable onItemMutated) {
        this.onItemMutated = onItemMutated;
    }

    public void updateMasterData(List<KategoriItem> kategori, List<GamePlatform> platform,
                                 List<RarityItem> rarity, List<Seller> sellers) {
        this.kategoriList = kategori != null ? kategori : new ArrayList<>();
        this.platformList = platform != null ? platform : new ArrayList<>();
        this.rarityList = rarity != null ? rarity : new ArrayList<>();
        this.sellerLookup = sellers != null ? sellers : new ArrayList<>();
        populateFilterCombos();
    }

    private void populateFilterCombos() {
        suppressFilterEvents = true;
        try {
            panel.getKategoriFilter().removeAllItems();
            panel.getKategoriFilter().addItem(new KategoriItem(0, "-- Semua Kategori --"));
            kategoriList.forEach(panel.getKategoriFilter()::addItem);

            panel.getPlatformFilter().removeAllItems();
            panel.getPlatformFilter().addItem(new GamePlatform(0, "-- Semua Platform --"));
            platformList.forEach(panel.getPlatformFilter()::addItem);

            panel.getRarityFilter().removeAllItems();
            panel.getRarityFilter().addItem(new RarityItem(0, "-- Semua Rarity --"));
            rarityList.forEach(panel.getRarityFilter()::addItem);
        } finally {
            suppressFilterEvents = false;
        }
    }

    private void setupListeners() {
        panel.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { triggerDebouncedSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { triggerDebouncedSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { triggerDebouncedSearch(); }
        });

        panel.getKategoriFilter().addActionListener(e -> onFilterChanged());
        panel.getPlatformFilter().addActionListener(e -> onFilterChanged());
        panel.getRarityFilter().addActionListener(e -> onFilterChanged());
        panel.getStatusFilter().addActionListener(e -> onFilterChanged());

        panel.getResetFilterButton().addActionListener(e -> resetFilters());
        panel.getRefreshButton().addActionListener(e -> loadItems());
        panel.getAddButton().addActionListener(e -> openItemDialog(null));
        panel.getEditButton().addActionListener(e -> editSelectedItem());
        panel.getDeleteButton().addActionListener(e -> deleteSelectedItem());

        panel.getItemTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelectedItem();
                }
            }
        });

        panel.getFirstPageBtn().addActionListener(e -> goToPage(1));
        panel.getPrevPageBtn().addActionListener(e -> goToPage(filter.getPage() - 1));
        panel.getNextPageBtn().addActionListener(e -> goToPage(filter.getPage() + 1));
        panel.getLastPageBtn().addActionListener(e -> goToPage(totalPages));
        panel.getPageSizeCombo().addActionListener(e -> {
            Integer size = (Integer) panel.getPageSizeCombo().getSelectedItem();
            if (size != null) {
                filter.setLimit(size);
                filter.setPage(1);
                loadItems();
            }
        });
    }

    private void triggerDebouncedSearch() {
        if (suppressFilterEvents) return;
        filter.setSearch(panel.getSearchField().getText());
        searchDebounceTimer.restart();
    }

    private void onFilterChanged() {
        if (suppressFilterEvents) return;
        KategoriItem k = (KategoriItem) panel.getKategoriFilter().getSelectedItem();
        GamePlatform p = (GamePlatform) panel.getPlatformFilter().getSelectedItem();
        RarityItem r = (RarityItem) panel.getRarityFilter().getSelectedItem();
        String status = (String) panel.getStatusFilter().getSelectedItem();

        filter.setIdKategori(k != null && k.getIdKategori() > 0 ? k.getIdKategori() : null);
        filter.setIdPlatform(p != null && p.getIdPlatform() > 0 ? p.getIdPlatform() : null);
        filter.setIdRarity(r != null && r.getIdRarity() > 0 ? r.getIdRarity() : null);
        filter.setStatus(status != null && !"ALL".equals(status) ? status : null);
        filter.setPage(1);
        loadItems();
    }

    private void resetFilters() {
        suppressFilterEvents = true;
        try {
            panel.getSearchField().setText("");
            if (panel.getKategoriFilter().getItemCount() > 0) panel.getKategoriFilter().setSelectedIndex(0);
            if (panel.getPlatformFilter().getItemCount() > 0) panel.getPlatformFilter().setSelectedIndex(0);
            if (panel.getRarityFilter().getItemCount() > 0) panel.getRarityFilter().setSelectedIndex(0);
            panel.getStatusFilter().setSelectedIndex(0);

            filter.setSearch("");
            filter.setIdKategori(null);
            filter.setIdPlatform(null);
            filter.setIdRarity(null);
            filter.setStatus(null);
            filter.setPage(1);
        } finally {
            suppressFilterEvents = false;
        }
        loadItems();
    }

    private void goToPage(int targetPage) {
        int clamped = Math.max(1, Math.min(totalPages, targetPage));
        if (clamped != filter.getPage()) {
            filter.setPage(clamped);
            loadItems();
        }
    }

    public void loadItems() {
        if (activeLoadWorker != null && !activeLoadWorker.isDone()) {
            activeLoadWorker.cancel(true);
        }
        activeLoadWorker = new LoadItemsWorker(mainFrame, mainFrame.getGlobalProgressBar(), itemApiClient, filter, result -> {
            panel.renderItems(result.getItems());
            PaginationMeta meta = result.getPagination();
            if (meta != null) {
                totalPages = Math.max(1, meta.getTotalPages());
                panel.getPageInfoLabel().setText("Halaman " + meta.getPage() + " / " + intFormat.format(totalPages));
                panel.getTotalLabel().setText(intFormat.format(meta.getTotalRecords()) + " Total Item");
                panel.getFirstPageBtn().setEnabled(meta.getPage() > 1);
                panel.getPrevPageBtn().setEnabled(meta.getPage() > 1);
                panel.getNextPageBtn().setEnabled(meta.getPage() < totalPages);
                panel.getLastPageBtn().setEnabled(meta.getPage() < totalPages);
            }
        });
        activeLoadWorker.execute();
    }

    private Item getSelectedItemOrWarn() {
        int row = panel.getItemTable().getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(mainFrame, "Pilih item pada tabel terlebih dahulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return panel.getTableModel().getItemAt(row);
    }

    private void editSelectedItem() {
        Item selected = getSelectedItemOrWarn();
        if (selected != null) {
            openItemDialog(selected);
        }
    }

    private void openItemDialog(Item itemToEdit) {
        if (sellerLookup.isEmpty() || kategoriList.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame,
                    "Data Seller atau Master Referensi belum termuat. Pastikan API PHP & MySQL aktif.",
                    "Perhatian", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ItemDialog dialog = new ItemDialog(mainFrame, itemToEdit, sellerLookup, kategoriList, platformList, rarityList);
        dialog.getSaveButton().addActionListener(e -> {
            Item validated = dialog.buildValidatedItem();
            if (validated == null) return;

            boolean isEdit = itemToEdit != null;
            new SaveItemWorker(dialog, mainFrame.getGlobalProgressBar(), itemApiClient, validated, isEdit, saved -> {
                dialog.dispose();
                loadItems();
                if (onItemMutated != null) onItemMutated.run();
            }).execute();
        });
        dialog.setVisible(true);
    }

    private void deleteSelectedItem() {
        Item selected = getSelectedItemOrWarn();
        if (selected != null) {
            deleteItem(selected);
        }
    }

    private void deleteItem(Item selected) {
        if (selected == null) return;
        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "Hapus item " + selected.getKodeItem() + " - " + selected.getNamaItem() + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new DeleteItemWorker(mainFrame, mainFrame.getGlobalProgressBar(), itemApiClient, selected.getIdItem(), unused -> {
                loadItems();
                if (onItemMutated != null) onItemMutated.run();
            }).execute();
        }
    }

    @Override
    public void onRealtimeEvent(String eventName, String rawJsonMessage) {
        if ("item_updated".equals(eventName) || "seller_updated".equals(eventName) || "referensi_updated".equals(eventName)) {
            loadItems();
        }
    }
}
