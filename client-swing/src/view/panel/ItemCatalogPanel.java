package view.panel;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

import model.GamePlatform;
import model.Item;
import model.KategoriItem;
import model.RarityItem;
import net.miginfocom.swing.MigLayout;
import view.tablemodel.ItemTableModel;
import view.ui.BadgeCellRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class ItemCatalogPanel extends JPanel {
    private static final String VIEW_CARDS = "CARDS";
    private static final String VIEW_TABLE = "TABLE";

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<KategoriItem> kategoriFilter = new JComboBox<>();
    private final JComboBox<GamePlatform> platformFilter = new JComboBox<>();
    private final JComboBox<RarityItem> rarityFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[] { "ALL", "Tersedia", "Habis", "Nonaktif" });

    private final JButton resetFilterButton = new JButton("Reset");
    private final JButton cardModeButton = new JButton("Kartu");
    private final JButton tableModeButton = new JButton("Tabel");

    private final JButton addButton = new JButton("+ Tambah Item");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Hapus");
    private final JButton refreshButton = new JButton("Refresh");

    private final RoundedPanel filterPanel = new RoundedPanel(ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
    private boolean compactFilterMode = false;
    private int currentCardCols = 4;

    private final CardLayout viewCardLayout = new CardLayout();
    private final JPanel dataContainer = new JPanel(viewCardLayout);
    private final JPanel cardGridPanel = new JPanel();
    private final JScrollPane cardScrollPane = new JScrollPane(cardGridPanel);

    private final ItemTableModel tableModel = new ItemTableModel();
    private final JTable itemTable = new JTable(tableModel);

    private final JButton firstPageBtn = new JButton("<<");
    private final JButton prevPageBtn = new JButton("<");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JButton nextPageBtn = new JButton(">");
    private final JButton lastPageBtn = new JButton(">>");
    private final JComboBox<Integer> pageSizeCombo = new JComboBox<>(new Integer[] { 24, 50, 100, 250, 500 });
    private final JLabel totalLabel = new JLabel("0 Total Item");

    private List<Item> currentItems = new ArrayList<>();
    private Consumer<Item> onCardEdit;
    private Consumer<Item> onCardDelete;
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public ItemCatalogPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 0", "[grow]", "[]12[grow]10[]"));

        // Baris Filter & Toolbar
        cardModeButton.addActionListener(e -> setViewMode(true));
        tableModeButton.addActionListener(e -> setViewMode(false));
        rebuildFilterGrid(false);
        add(filterPanel, "growx, wrap");

        // View Container (Kartu ala Screenshot 2 & Tabel 500k)
        cardGridPanel.setBackground(ModernColors.CANVAS_BG);
        cardScrollPane.setBorder(BorderFactory.createEmptyBorder());
        cardScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        cardScrollPane.getViewport().setBackground(ModernColors.CANVAS_BG);

        styleModernTable();
        JScrollPane tableScroll = new JScrollPane(itemTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        tableScroll.getViewport().setBackground(Color.WHITE);

        dataContainer.setOpaque(false);
        dataContainer.add(cardScrollPane, VIEW_CARDS);
        dataContainer.add(tableScroll, VIEW_TABLE);
        add(dataContainer, "grow, wrap");

        // Footer Pagination + Action Bar
        pageSizeCombo.setSelectedItem(24);
        RoundedPanel pagingBar = new RoundedPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow][][][][][][][grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        pagingBar.add(totalLabel, "left");
        pagingBar.add(firstPageBtn);
        pagingBar.add(prevPageBtn);
        pagingBar.add(pageInfoLabel, "gapx 8");
        pagingBar.add(nextPageBtn);
        pagingBar.add(lastPageBtn);
        pagingBar.add(new JLabel("Baris/hal:"), "gapleft 10");
        pagingBar.add(pageSizeCombo, "right");
        add(pagingBar, "growx");

        setViewMode(true);
    }

    public void setCardCallbacks(Consumer<Item> onCardEdit, Consumer<Item> onCardDelete) {
        this.onCardEdit = onCardEdit;
        this.onCardDelete = onCardDelete;
    }

    public void renderItems(List<Item> items) {
        this.currentItems = items != null ? items : new ArrayList<>();
        tableModel.setItems(this.currentItems);
        rebuildCards();
    }

    private void rebuildCards() {
        cardGridPanel.removeAll();
        cardGridPanel.setLayout(new MigLayout("fillx, wrap " + currentCardCols + ", insets 4, gap 14 14",
                repeatColumnConstraints(currentCardCols)));

        if (currentItems.isEmpty()) {
            JLabel empty = new JLabel("Tidak ada data item yang sesuai filter.", SwingConstants.CENTER);
            empty.setForeground(ModernColors.TEXT_MUTED);
            empty.setFont(empty.getFont().deriveFont(Font.PLAIN, 13f));
            cardGridPanel.add(empty, "span, growx, h 120!");
        } else {
            for (Item it : currentItems) {
                cardGridPanel.add(buildItemCard(it), "growx, top");
            }
        }
        cardGridPanel.revalidate();
        cardGridPanel.repaint();
    }

    private String repeatColumnConstraints(int cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols; i++) {
            sb.append("[grow, fill]");
        }
        return sb.toString();
    }

    private JPanel buildItemCard(Item it) {
        RoundedPanel card = new RoundedPanel(new MigLayout("fillx, insets 0, wrap 1", "[grow, fill]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

        // Top visual banner (matching Screenshot 2 clean header box)
        RoundedPanel banner = new RoundedPanel(new MigLayout("fill, insets 10 12 10 12", "[grow][]"),
                new Color(248, 250, 252), null, 12);
        JLabel platformTag = new JLabel(it.getNamaPlatform() != null ? it.getNamaPlatform() : "Platform");
        platformTag.setFont(platformTag.getFont().deriveFont(Font.BOLD, 11f));
        platformTag.setForeground(ModernColors.TEXT_MUTED);
        StatusBadge rarityBadge = StatusBadge.forSemantic(it.getNamaRarity());
        banner.add(platformTag, "left, top");
        banner.add(rarityBadge, "right, top");
        card.add(banner, "h 76!, gap 6 6 6 0");

        // Body content
        JPanel body = new JPanel(new MigLayout("fillx, insets 10 14 8 14, wrap 1", "[grow]"));
        body.setOpaque(false);

        JPanel codeRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        codeRow.setOpaque(false);
        JLabel codeLbl = new JLabel(it.getKodeItem());
        codeLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        codeLbl.setForeground(ModernColors.PRIMARY);

        String badgeText = it.getStok() > 1 ? "Stok: " + it.getStok() : it.getStatus();
        StatusBadge stockBadge = "Tersedia".equals(it.getStatus())
                ? new StatusBadge(badgeText, ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG)
                : StatusBadge.forSemantic(it.getStatus());

        codeRow.add(codeLbl, "left");
        codeRow.add(stockBadge, "right");
        body.add(codeRow, "growx");

        JLabel nameLbl = new JLabel("<html><body style='width:185px'>" + escapeHtml(it.getNamaItem()) + "</body></html>");
        nameLbl.setFont(nameLbl.getFont().deriveFont(Font.BOLD, 13f));
        nameLbl.setForeground(ModernColors.TEXT_DARK);
        body.add(nameLbl, "gaptop 6, h 36!");

        String priceText = rupiahFormat.format(it.getHargaDasar());
        JLabel metaLbl = new JLabel("Seller: " + (it.getNamaSeller() != null ? it.getNamaSeller() : "-")
                + " • " + priceText);
        metaLbl.setFont(metaLbl.getFont().deriveFont(Font.PLAIN, 11.5f));
        metaLbl.setForeground(ModernColors.TEXT_MUTED);
        body.add(metaLbl, "gaptop 4");

        card.add(body, "growx");
        card.add(new JSeparator(), "growx, gapleft 12, gapright 12");

        // Footer row
        JPanel footer = new JPanel(new MigLayout("fillx, insets 8 14 12 14", "[grow][][]"));
        footer.setOpaque(false);
        JLabel catLbl = new JLabel(it.getNamaKategori() != null ? it.getNamaKategori() : "-");
        catLbl.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        catLbl.setForeground(ModernColors.TEXT_MUTED);

        JButton cardEditBtn = new JButton("Kelola");
        cardEditBtn.setFont(cardEditBtn.getFont().deriveFont(Font.BOLD, 11.5f));
        cardEditBtn.addActionListener(e -> {
            if (onCardEdit != null) onCardEdit.accept(it);
        });

        JButton cardDelBtn = new JButton("Hapus");
        cardDelBtn.setFont(cardDelBtn.getFont().deriveFont(Font.PLAIN, 11.5f));
        cardDelBtn.setForeground(ModernColors.BADGE_RED_FG);
        cardDelBtn.addActionListener(e -> {
            if (onCardDelete != null) onCardDelete.accept(it);
        });

        footer.add(catLbl, "left");
        footer.add(cardDelBtn, "h 28!");
        footer.add(cardEditBtn, "h 28!");
        card.add(footer, "growx");

        return card;
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void setViewMode(boolean isCards) {
        viewCardLayout.show(dataContainer, isCards ? VIEW_CARDS : VIEW_TABLE);
        cardModeButton.setBackground(isCards ? ModernColors.PRIMARY : Color.WHITE);
        cardModeButton.setForeground(isCards ? Color.WHITE : ModernColors.TEXT_DARK);
        tableModeButton.setBackground(!isCards ? ModernColors.PRIMARY : Color.WHITE);
        tableModeButton.setForeground(!isCards ? Color.WHITE : ModernColors.TEXT_DARK);
        editButton.setVisible(!isCards);
        deleteButton.setVisible(!isCards);
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 860;
        if (shouldCompact != compactFilterMode) {
            compactFilterMode = shouldCompact;
            rebuildFilterGrid(shouldCompact);
        }

        int targetCols = containerWidth >= 1060 ? 4 : (containerWidth >= 780 ? 3 : (containerWidth >= 520 ? 2 : 1));
        if (targetCols != currentCardCols) {
            currentCardCols = targetCols;
            rebuildCards();
        }
    }

    private void rebuildFilterGrid(boolean compact) {
        filterPanel.removeAll();

        JPanel modeAndAction = new JPanel(new MigLayout("insets 0", "[]4[]8[]4[]4[]"));
        modeAndAction.setOpaque(false);
        modeAndAction.add(cardModeButton);
        modeAndAction.add(tableModeButton);
        modeAndAction.add(refreshButton);
        modeAndAction.add(editButton);
        modeAndAction.add(deleteButton);

        if (compact) {
            filterPanel.setLayout(new MigLayout("fillx, wrap 2, insets 10 14 10 14", "[][grow]"));
            filterPanel.add(new JLabel("Cari:"));
            filterPanel.add(searchField, "growx");
            filterPanel.add(new JLabel("Kategori:"));
            filterPanel.add(kategoriFilter, "growx");
            filterPanel.add(new JLabel("Platform:"));
            filterPanel.add(platformFilter, "growx");
            filterPanel.add(new JLabel("Rarity:"));
            filterPanel.add(rarityFilter, "growx");
            filterPanel.add(new JLabel("Status:"));
            filterPanel.add(statusFilter, "growx");
            filterPanel.add(resetFilterButton, "left");
            filterPanel.add(modeAndAction, "right");
        } else {
            filterPanel.setLayout(new MigLayout("fillx, wrap 6, insets 10 14 10 14", "[][grow][][grow][][grow]"));
            filterPanel.add(new JLabel("Cari Nama/Kode:"));
            filterPanel.add(searchField, "growx");
            filterPanel.add(new JLabel("Kategori:"));
            filterPanel.add(kategoriFilter, "growx");
            filterPanel.add(new JLabel("Platform:"));
            filterPanel.add(platformFilter, "growx");
            filterPanel.add(new JLabel("Rarity:"));
            filterPanel.add(rarityFilter, "growx");
            filterPanel.add(new JLabel("Status:"));
            JPanel statusAndReset = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
            statusAndReset.setOpaque(false);
            statusAndReset.add(statusFilter, "growx");
            statusAndReset.add(resetFilterButton);
            filterPanel.add(statusAndReset, "growx");
            filterPanel.add(modeAndAction, "span 2, right");
        }
        filterPanel.revalidate();
        filterPanel.repaint();
    }

    private void styleModernTable() {
        itemTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemTable.setRowHeight(36);
        itemTable.setShowHorizontalLines(true);
        itemTable.setShowVerticalLines(false);
        itemTable.setGridColor(ModernColors.BORDER_LIGHT);
        itemTable.getTableHeader().setFont(itemTable.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        itemTable.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        itemTable.getTableHeader().setBackground(new Color(248, 250, 252));

        itemTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        itemTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        itemTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
                if (!isSelected) lbl.setForeground(ModernColors.PRIMARY);
                return lbl;
            }
        });
        itemTable.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        itemTable.getColumnModel().getColumn(6).setPreferredWidth(230);
        itemTable.getColumnModel().getColumn(9).setCellRenderer(new BadgeCellRenderer());
    }

    public JTextField getSearchField() { return searchField; }
    public JComboBox<KategoriItem> getKategoriFilter() { return kategoriFilter; }
    public JComboBox<GamePlatform> getPlatformFilter() { return platformFilter; }
    public JComboBox<RarityItem> getRarityFilter() { return rarityFilter; }
    public JComboBox<String> getStatusFilter() { return statusFilter; }
    public JButton getResetFilterButton() { return resetFilterButton; }

    public JButton getAddButton() { return addButton; }
    public JButton getEditButton() { return editButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getRefreshButton() { return refreshButton; }

    public JTable getItemTable() { return itemTable; }
    public ItemTableModel getTableModel() { return tableModel; }

    public JButton getFirstPageBtn() { return firstPageBtn; }
    public JButton getPrevPageBtn() { return prevPageBtn; }
    public JLabel getPageInfoLabel() { return pageInfoLabel; }
    public JButton getNextPageBtn() { return nextPageBtn; }
    public JButton getLastPageBtn() { return lastPageBtn; }
    public JComboBox<Integer> getPageSizeCombo() { return pageSizeCombo; }
    public JLabel getTotalLabel() { return totalLabel; }
}
