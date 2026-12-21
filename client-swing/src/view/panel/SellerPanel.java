package view.panel;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import net.miginfocom.swing.MigLayout;
import view.tablemodel.SellerTableModel;
import view.ui.BadgeCellRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;

public class SellerPanel extends JPanel {
    private final JTextField searchField = new JTextField(24);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[] { "ALL", "Terverifikasi", "Belum Verifikasi", "Ditolak" });

    private final JButton addButton = new JButton("+ Tambah Seller");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Hapus");
    private final JButton refreshButton = new JButton("Refresh");

    private final SellerTableModel tableModel = new SellerTableModel();
    private final JTable sellerTable = new JTable(tableModel);

    private final JButton prevPageBtn = new JButton("<");
    private final JButton nextPageBtn = new JButton(">");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JLabel totalLabel = new JLabel("0 Seller");

    public SellerPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 0", "[grow]", "[]12[grow]10[]"));

        RoundedPanel filterBar = new RoundedPanel(new MigLayout("fillx, insets 10 14 10 14", "[][grow][][][][][]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
        filterBar.add(new JLabel("Cari Seller:"));
        filterBar.add(searchField, "growx");
        filterBar.add(new JLabel("Verifikasi:"));
        filterBar.add(statusFilter);
        filterBar.add(refreshButton);
        filterBar.add(editButton);
        filterBar.add(deleteButton);
        add(filterBar, "growx, wrap");

        RoundedPanel tableCard = new RoundedPanel(new MigLayout("fill, insets 12", "[grow]", "[grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
        sellerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sellerTable.setRowHeight(38);
        sellerTable.setShowHorizontalLines(true);
        sellerTable.setShowVerticalLines(false);
        sellerTable.setGridColor(ModernColors.BORDER_LIGHT);
        sellerTable.getTableHeader().setFont(sellerTable.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        sellerTable.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        sellerTable.getTableHeader().setBackground(new Color(248, 250, 252));
        sellerTable.getColumnModel().getColumn(3).setCellRenderer(new BadgeCellRenderer());

        JScrollPane sp = new JScrollPane(sellerTable);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, "grow");
        add(tableCard, "grow, wrap");

        RoundedPanel pagingPanel = new RoundedPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow][][][][grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        pagingPanel.add(totalLabel, "left");
        pagingPanel.add(prevPageBtn);
        pagingPanel.add(pageInfoLabel, "gapx 8");
        pagingPanel.add(nextPageBtn, "wrap");
        add(pagingPanel, "growx");
    }

    public JTextField getSearchField() { return searchField; }
    public JComboBox<String> getStatusFilter() { return statusFilter; }
    public JButton getAddButton() { return addButton; }
    public JButton getEditButton() { return editButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getRefreshButton() { return refreshButton; }
    public JTable getSellerTable() { return sellerTable; }
    public SellerTableModel getTableModel() { return tableModel; }
    public JButton getPrevPageBtn() { return prevPageBtn; }
    public JButton getNextPageBtn() { return nextPageBtn; }
    public JLabel getPageInfoLabel() { return pageInfoLabel; }
    public JLabel getTotalLabel() { return totalLabel; }
}
