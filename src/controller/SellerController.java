package controller;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import api.RealtimeEventListener;
import api.SellerApiClient;
import model.PaginationMeta;
import model.Seller;
import view.MainFrame;
import view.dialog.SellerDialog;
import view.panel.SellerPanel;
import worker.seller.DeleteSellerWorker;
import worker.seller.LoadSellersWorker;
import worker.seller.SaveSellerWorker;

public class SellerController implements RealtimeEventListener {
    private final MainFrame mainFrame;
    private final SellerPanel panel;
    private final SellerApiClient apiClient;

    private int currentPage = 1;
    private int totalPages = 1;
    private final Timer searchTimer;
    private LoadSellersWorker activeLoadWorker;
    private Runnable onSellersChanged;

    public SellerController(MainFrame mainFrame, SellerApiClient apiClient) {
        this.mainFrame = mainFrame;
        this.panel = mainFrame.getSellerPanel();
        this.apiClient = apiClient;

        this.searchTimer = new Timer(300, e -> {
            currentPage = 1;
            loadSellers();
        });
        this.searchTimer.setRepeats(false);

        setupListeners();
    }

    public void setOnSellersChanged(Runnable onSellersChanged) {
        this.onSellersChanged = onSellersChanged;
    }

    private void setupListeners() {
        panel.getSearchField().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { searchTimer.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { searchTimer.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { searchTimer.restart(); }
        });
        panel.getStatusFilter().addActionListener(e -> {
            currentPage = 1;
            loadSellers();
        });
        panel.getRefreshButton().addActionListener(e -> loadSellers());
        panel.getAddButton().addActionListener(e -> openSellerDialog(null));
        panel.getEditButton().addActionListener(e -> editSelectedSeller());
        panel.getDeleteButton().addActionListener(e -> deleteSelectedSeller());

        panel.getSellerTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelectedSeller();
                }
            }
        });

        panel.getPrevPageBtn().addActionListener(e -> {
            if (currentPage > 1) {
                currentPage--;
                loadSellers();
            }
        });
        panel.getNextPageBtn().addActionListener(e -> {
            if (currentPage < totalPages) {
                currentPage++;
                loadSellers();
            }
        });
    }

    public void loadSellers() {
        if (activeLoadWorker != null && !activeLoadWorker.isDone()) {
            activeLoadWorker.cancel(true);
        }
        String search = panel.getSearchField().getText();
        String status = (String) panel.getStatusFilter().getSelectedItem();

        activeLoadWorker = new LoadSellersWorker(mainFrame, mainFrame.getGlobalProgressBar(), apiClient, search, status, currentPage, 50, result -> {
            panel.getTableModel().setSellers(result.getItems());
            PaginationMeta meta = result.getPagination();
            if (meta != null) {
                totalPages = Math.max(1, meta.getTotalPages());
                panel.getPageInfoLabel().setText("Halaman " + meta.getPage() + " / " + totalPages);
                panel.getTotalLabel().setText(meta.getTotalRecords() + " Seller");
                panel.getPrevPageBtn().setEnabled(meta.getPage() > 1);
                panel.getNextPageBtn().setEnabled(meta.getPage() < totalPages);
            }
        });
        activeLoadWorker.execute();
    }

    private void editSelectedSeller() {
        int row = panel.getSellerTable().getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(mainFrame, "Pilih seller pada tabel terlebih dahulu.");
            return;
        }
        openSellerDialog(panel.getTableModel().getSellerAt(row));
    }

    private void openSellerDialog(Seller sellerToEdit) {
        SellerDialog dialog = new SellerDialog(mainFrame, sellerToEdit);
        dialog.getSaveButton().addActionListener(e -> {
            Seller validated = dialog.buildValidatedSeller();
            if (validated == null) return;

            boolean isEdit = sellerToEdit != null;
            new SaveSellerWorker(dialog, mainFrame.getGlobalProgressBar(), apiClient, validated, isEdit, saved -> {
                dialog.dispose();
                loadSellers();
                if (onSellersChanged != null) onSellersChanged.run();
            }).execute();
        });
        dialog.setVisible(true);
    }

    private void deleteSelectedSeller() {
        int row = panel.getSellerTable().getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(mainFrame, "Pilih seller yang ingin dihapus.");
            return;
        }
        Seller selected = panel.getTableModel().getSellerAt(row);
        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "Hapus seller " + selected.getNamaSeller() + " (#" + selected.getIdSeller() + ")?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            new DeleteSellerWorker(mainFrame, mainFrame.getGlobalProgressBar(), apiClient, selected.getIdSeller(), unused -> {
                loadSellers();
                if (onSellersChanged != null) onSellersChanged.run();
            }).execute();
        }
    }

    @Override
    public void onRealtimeEvent(String eventName, String rawJsonMessage) {
        if ("seller_updated".equals(eventName)) {
            loadSellers();
        }
    }
}
