package view.panel;

import java.awt.Color;
import java.awt.Component;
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
import javax.swing.table.DefaultTableCellRenderer;

import model.JalurPenjualan;
import net.miginfocom.swing.MigLayout;
import view.tablemodel.KurasiLotTableModel;
import view.ui.BadgeCellRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;

public class KurasiLotPanel extends JPanel {
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<JalurPenjualan> jalurFilter = new JComboBox<>();
    private final JComboBox<String> kurasiFilter = new JComboBox<>(
            new String[] { "ALL", "Menunggu", "Disetujui", "Ditolak" });
    private final JComboBox<String> lotFilter = new JComboBox<>(
            new String[] { "ALL", "Pending", "Siap Tayang", "Terjadwal", "Berlangsung", "Selesai", "Batal" });

    private final JButton addButton = new JButton("+ Kurasi Lot Baru");
    private final JButton prosesKurasiButton = new JButton("Proses Kurasi");
    private final JButton deleteButton = new JButton("Hapus");
    private final JButton refreshButton = new JButton("Refresh");

    private final RoundedPanel filterPanel = new RoundedPanel(ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
    private boolean compactMode = false;

    private final KurasiLotTableModel tableModel = new KurasiLotTableModel();
    private final JTable table = new JTable(tableModel);

    private final JButton firstBtn = new JButton("<<");
    private final JButton prevBtn = new JButton("<");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JButton nextBtn = new JButton(">");
    private final JButton lastBtn = new JButton(">>");
    private final JLabel totalLabel = new JLabel("0 Lot");

    public KurasiLotPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 0", "[grow]", "[]12[grow]10[]"));

        rebuildFilterGrid(false);
        add(filterPanel, "growx, wrap");

        RoundedPanel tableCard = new RoundedPanel(new MigLayout("fill, insets 12", "[grow]", "[grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
        styleModernTable();

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, "grow");
        add(tableCard, "grow, wrap");

        RoundedPanel paging = new RoundedPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow][][][][][][grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        paging.add(totalLabel, "left");
        paging.add(firstBtn);
        paging.add(prevBtn);
        paging.add(pageInfoLabel, "gapx 8");
        paging.add(nextBtn);
        paging.add(lastBtn, "wrap");
        add(paging, "growx");
    }

    private void styleModernTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(38);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ModernColors.BORDER_LIGHT);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        table.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        table.getTableHeader().setBackground(new Color(248, 250, 252));

        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                lbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
                if (!isSelected) lbl.setForeground(ModernColors.PRIMARY);
                return lbl;
            }
        });
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new BadgeCellRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new BadgeCellRenderer());
        table.getColumnModel().getColumn(8).setPreferredWidth(220);
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 860;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildFilterGrid(shouldCompact);
        }
    }

    private void rebuildFilterGrid(boolean compact) {
        filterPanel.removeAll();
        JPanel actions = new JPanel(new MigLayout("insets 0", "[]6[]6[]"));
        actions.setOpaque(false);
        actions.add(refreshButton);
        actions.add(prosesKurasiButton);
        actions.add(deleteButton);

        if (compact) {
            filterPanel.setLayout(new MigLayout("fillx, wrap 2, insets 10 14 10 14", "[][grow]"));
        } else {
            filterPanel.setLayout(new MigLayout("fillx, wrap 4, insets 10 14 10 14", "[][grow][][grow]"));
        }
        filterPanel.add(new JLabel("Cari Item / Kode:"));
        filterPanel.add(searchField, "growx");
        filterPanel.add(new JLabel("Jalur Penjualan:"));
        filterPanel.add(jalurFilter, "growx");
        filterPanel.add(new JLabel("Status Kurasi:"));
        filterPanel.add(kurasiFilter, "growx");
        filterPanel.add(new JLabel("Status Lot:"));
        JPanel lotAndAct = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        lotAndAct.setOpaque(false);
        lotAndAct.add(lotFilter, "growx");
        lotAndAct.add(actions);
        filterPanel.add(lotAndAct, "growx");

        filterPanel.revalidate();
        filterPanel.repaint();
    }

    public JTextField getSearchField() { return searchField; }
    public JComboBox<JalurPenjualan> getJalurFilter() { return jalurFilter; }
    public JComboBox<String> getKurasiFilter() { return kurasiFilter; }
    public JComboBox<String> getLotFilter() { return lotFilter; }
    public JButton getAddButton() { return addButton; }
    public JButton getProsesKurasiButton() { return prosesKurasiButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getRefreshButton() { return refreshButton; }
    public KurasiLotTableModel getTableModel() { return tableModel; }
    public JTable getTable() { return table; }
    public JButton getFirstBtn() { return firstBtn; }
    public JButton getPrevBtn() { return prevBtn; }
    public JLabel getPageInfoLabel() { return pageInfoLabel; }
    public JButton getNextBtn() { return nextBtn; }
    public JButton getLastBtn() { return lastBtn; }
    public JLabel getTotalLabel() { return totalLabel; }
}
