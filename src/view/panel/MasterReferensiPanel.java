package view.panel;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;

import model.GamePlatform;
import model.JalurPenjualan;
import model.KategoriItem;
import model.RarityItem;
import net.miginfocom.swing.MigLayout;
import view.tablemodel.ReferensiTableModel;
import view.ui.BadgeCellRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class MasterReferensiPanel extends JPanel {
    private final JTabbedPane tabbedPane = new JTabbedPane();

    private final ReferensiTableModel<KategoriItem> kategoriModel = new ReferensiTableModel<>(
            new String[] { "KODE", "NAMA KATEGORI", "TIPE", "STATUS" },
            k -> new Object[] { "CAT-" + String.format("%03d", k.getIdKategori()), k.getNamaKategori(), "Master Kategori", "Aktif" });

    private final ReferensiTableModel<GamePlatform> platformModel = new ReferensiTableModel<>(
            new String[] { "KODE", "NAMA PLATFORM", "TIPE", "STATUS" },
            p -> new Object[] { "PLT-" + String.format("%03d", p.getIdPlatform()), p.getNamaPlatform(), "Game Platform", "Aktif" });

    private final ReferensiTableModel<RarityItem> rarityModel = new ReferensiTableModel<>(
            new String[] { "KODE", "NAMA RARITY", "TIPE", "STATUS" },
            r -> new Object[] { "RAR-" + String.format("%03d", r.getIdRarity()), r.getNamaRarity(), "Tier Rarity", "Aktif" });

    private final ReferensiTableModel<JalurPenjualan> jalurModel = new ReferensiTableModel<>(
            new String[] { "KODE", "NAMA JALUR PENJUALAN", "TIPE", "STATUS" },
            j -> new Object[] { "JLR-" + String.format("%03d", j.getIdJalurPenjualan()), j.getNamaJalur(), "Jalur Lot", "Aktif" });

    private final JTable kategoriTable = new JTable(kategoriModel);
    private final JTable platformTable = new JTable(platformModel);
    private final JTable rarityTable = new JTable(rarityModel);
    private final JTable jalurTable = new JTable(jalurModel);

    private final JButton addButton = new JButton("+ Tambah Referensi");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Hapus");
    private final JButton refreshButton = new JButton("Refresh");

    private final JLabel activeCountLabel = new JLabel("0 Data Aktif");
    private final JPanel summaryCardsList = new JPanel(new MigLayout("fillx, insets 0, wrap 1", "[grow, fill]", "[]10[]10[]"));
    private final JPanel gridContainer = new JPanel();
    private final RoundedPanel leftCard = new RoundedPanel(new MigLayout("fill, insets 18", "[grow]", "[]12[grow]10[]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private final RoundedPanel rightCard = new RoundedPanel(new MigLayout("fill, insets 18", "[grow]", "[]14[grow]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private boolean compactMode = false;

    public MasterReferensiPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 24 28 18 28", "[grow]", "[]18[grow]"));

        // Header Row (Matching Screenshot 1)
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("1. Master & Referensi");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Kelola kategori item, game platform, tingkat rarity, dan jalur penjualan lot terverifikasi.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        stylePrimaryButton(addButton);

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(addButton, "right, h 38!");
        add(headerRow, "growx, wrap");

        // Left Card: Master Table + Tabs
        JPanel leftHeader = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        leftHeader.setOpaque(false);
        JLabel leftTitle = new JLabel("Tabel Master Referensi");
        leftTitle.setFont(leftTitle.getFont().deriveFont(Font.BOLD, 15f));
        leftTitle.setForeground(ModernColors.TEXT_DARK);
        activeCountLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        activeCountLabel.setForeground(ModernColors.TEXT_MUTED);
        leftHeader.add(leftTitle, "left");
        leftHeader.add(activeCountLabel, "right");
        leftCard.add(leftHeader, "growx, wrap");

        for (JTable tbl : new JTable[] { kategoriTable, platformTable, rarityTable, jalurTable }) {
            styleModernTable(tbl);
        }

        tabbedPane.addTab("Kategori Item", wrapTableScroll(kategoriTable));
        tabbedPane.addTab("Game Platform", wrapTableScroll(platformTable));
        tabbedPane.addTab("Rarity Item", wrapTableScroll(rarityTable));
        tabbedPane.addTab("Jalur Penjualan", wrapTableScroll(jalurTable));
        tabbedPane.addChangeListener(e -> updateActiveCount());
        leftCard.add(tabbedPane, "grow, wrap");

        JPanel tableActions = new JPanel(new MigLayout("insets 0", "[]8[]8[]"));
        tableActions.setOpaque(false);
        styleOutlineButton(editButton);
        styleOutlineButton(deleteButton);
        styleOutlineButton(refreshButton);
        tableActions.add(refreshButton);
        tableActions.add(editButton);
        tableActions.add(deleteButton);
        leftCard.add(tableActions, "right");

        // Right Card: Ringkasan Referensi (Matching Screenshot 1 right column)
        JPanel rightHeader = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        rightHeader.setOpaque(false);
        JLabel rightTitle = new JLabel("Ringkasan Referensi Aktif");
        rightTitle.setFont(rightTitle.getFont().deriveFont(Font.BOLD, 15f));
        rightTitle.setForeground(ModernColors.TEXT_DARK);
        JLabel iconLbl = new JLabel("DB");
        iconLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        iconLbl.setForeground(ModernColors.PRIMARY);
        rightHeader.add(rightTitle, "left");
        rightHeader.add(iconLbl, "right");
        rightCard.add(rightHeader, "growx, wrap");

        summaryCardsList.setOpaque(false);
        rightCard.add(summaryCardsList, "growx, top");

        gridContainer.setOpaque(false);
        rebuildGrid(false);
        add(gridContainer, "grow");
    }

    private JScrollPane wrapTableScroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    private void styleModernTable(JTable tbl) {
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl.setRowHeight(40);
        tbl.setShowHorizontalLines(true);
        tbl.setShowVerticalLines(false);
        tbl.setGridColor(ModernColors.BORDER_LIGHT);
        tbl.setBackground(Color.WHITE);
        tbl.getTableHeader().setFont(tbl.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        tbl.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        tbl.getTableHeader().setBackground(new Color(248, 250, 252));

        // Kolom 0 (KODE) berwarna biru monospace seperti Screenshot 1
        tbl.getColumnModel().getColumn(0).setPreferredWidth(90);
        tbl.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
                if (!isSelected) {
                    lbl.setForeground(ModernColors.PRIMARY);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return lbl;
            }
        });
        tbl.getColumnModel().getColumn(1).setPreferredWidth(220);
        tbl.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12.5f));
                return lbl;
            }
        });
        tbl.getColumnModel().getColumn(3).setPreferredWidth(90);
        tbl.getColumnModel().getColumn(3).setCellRenderer(new BadgeCellRenderer());
    }

    public void refreshSummaryCards(List<KategoriItem> kList, List<GamePlatform> pList,
                                    List<RarityItem> rList, List<JalurPenjualan> jList) {
        updateActiveCount();
        summaryCardsList.removeAll();
        summaryCardsList.add(buildSummaryItemCard("Kategori Item",
                (kList != null ? kList.size() : 0) + " kategori terdaftar", "Aktif", 0));
        summaryCardsList.add(buildSummaryItemCard("Game & Platform",
                (pList != null ? pList.size() : 0) + " platform game aktif", "Aktif", 1));
        summaryCardsList.add(buildSummaryItemCard("Tingkat Rarity Item",
                (rList != null ? rList.size() : 0) + " level kelangkaan", "Aktif", 2));
        summaryCardsList.add(buildSummaryItemCard("Jalur Penjualan Lot",
                (jList != null ? jList.size() : 0) + " jalur (Auction / Flash Sale)", "Aktif", 3));
        summaryCardsList.revalidate();
        summaryCardsList.repaint();
    }

    private JPanel buildSummaryItemCard(String title, String subtitle, String badgeText, int targetTabIndex) {
        RoundedPanel card = new RoundedPanel(new MigLayout("fillx, insets 12 14 12 14", "[grow][]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 10);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel textCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        textCol.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
        t.setForeground(ModernColors.TEXT_DARK);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        s.setForeground(ModernColors.TEXT_MUTED);
        textCol.add(t);
        textCol.add(s, "gaptop 2");

        card.add(textCol, "left");
        card.add(StatusBadge.forSemantic(badgeText), "right");
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                tabbedPane.setSelectedIndex(targetTabIndex);
            }
        });
        return card;
    }

    private void updateActiveCount() {
        int count = switch (tabbedPane.getSelectedIndex()) {
            case 0 -> kategoriModel.getRowCount();
            case 1 -> platformModel.getRowCount();
            case 2 -> rarityModel.getRowCount();
            case 3 -> jalurModel.getRowCount();
            default -> 0;
        };
        String label = switch (tabbedPane.getSelectedIndex()) {
            case 0 -> " Kategori Aktif";
            case 1 -> " Platform Aktif";
            case 2 -> " Rarity Aktif";
            case 3 -> " Jalur Aktif";
            default -> " Data Aktif";
        };
        activeCountLabel.setText(count + label);
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 880;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildGrid(shouldCompact);
        }
    }

    private void rebuildGrid(boolean compact) {
        gridContainer.removeAll();
        if (compact) {
            gridContainer.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[grow][]"));
            gridContainer.add(leftCard, "grow");
            gridContainer.add(rightCard, "growx");
        } else {
            gridContainer.setLayout(new MigLayout("fill, insets 0", "[62%, grow]18[38%, grow]", "[grow]"));
            gridContainer.add(leftCard, "grow");
            gridContainer.add(rightCard, "growx, top");
        }
        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private void stylePrimaryButton(JButton btn) {
        btn.setBackground(ModernColors.PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12.5f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    private void styleOutlineButton(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ModernColors.TEXT_DARK);
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
    }

    public String getActiveType() {
        return switch (tabbedPane.getSelectedIndex()) {
            case 0 -> "kategori";
            case 1 -> "platform";
            case 2 -> "rarity";
            case 3 -> "jalur";
            default -> "kategori";
        };
    }

    public JTabbedPane getTabbedPane() { return tabbedPane; }
    public ReferensiTableModel<KategoriItem> getKategoriModel() { return kategoriModel; }
    public ReferensiTableModel<GamePlatform> getPlatformModel() { return platformModel; }
    public ReferensiTableModel<RarityItem> getRarityModel() { return rarityModel; }
    public ReferensiTableModel<JalurPenjualan> getJalurModel() { return jalurModel; }
    public JTable getKategoriTable() { return kategoriTable; }
    public JTable getPlatformTable() { return platformTable; }
    public JTable getRarityTable() { return rarityTable; }
    public JTable getJalurTable() { return jalurTable; }
    public JButton getAddButton() { return addButton; }
    public JButton getEditButton() { return editButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getRefreshButton() { return refreshButton; }
}
