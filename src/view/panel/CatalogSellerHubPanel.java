package view.panel;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;

/**
 * Halaman "2. Katalog & Kurasi Seller" sesuai desain Admin Shell Screenshot 2,
 * menggabungkan sub-modul: Katalog Item (500k), Data Seller, dan Kurasi & Status Lot.
 */
public class CatalogSellerHubPanel extends JPanel {
    public static final String TAB_ITEMS = "ITEMS";
    public static final String TAB_SELLERS = "SELLERS";
    public static final String TAB_KURASI = "KURASI";

    private final ItemCatalogPanel itemCatalogPanel = new ItemCatalogPanel();
    private final SellerPanel sellerPanel = new SellerPanel();
    private final KurasiLotPanel kurasiLotPanel = new KurasiLotPanel();

    private final CardLayout subCards = new CardLayout();
    private final JPanel subContent = new JPanel(subCards);

    private final JButton tabItemsBtn = new JButton("Katalog Item (500k)");
    private final JButton tabSellersBtn = new JButton("Data Seller");
    private final JButton tabKurasiBtn = new JButton("Kurasi & Status Lot");
    private final JButton primaryActionBtn = new JButton("+ Tambah Item");

    private String activeTab = TAB_ITEMS;

    public CatalogSellerHubPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 24 28 18 28", "[grow]", "[]12[]14[grow]"));

        // Header Row (Matching Screenshot 2)
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("2. Katalog & Kurasi Seller");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Verifikasi aset digital, kelola profil seller, kurasi lot lelang/flash sale, dan filter 500k data.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        primaryActionBtn.setBackground(ModernColors.PRIMARY);
        primaryActionBtn.setForeground(Color.WHITE);
        primaryActionBtn.setFont(primaryActionBtn.getFont().deriveFont(Font.BOLD, 12.5f));
        primaryActionBtn.putClientProperty("JButton.buttonType", "roundRect");
        primaryActionBtn.addActionListener(e -> triggerPrimaryAction());

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(primaryActionBtn, "right, h 38!");
        add(headerRow, "growx, wrap");

        // Sub-module pill switcher
        JPanel subTabBar = new JPanel(new MigLayout("insets 0", "[]8[]8[]"));
        subTabBar.setOpaque(false);
        tabItemsBtn.addActionListener(e -> switchSubTab(TAB_ITEMS));
        tabSellersBtn.addActionListener(e -> switchSubTab(TAB_SELLERS));
        tabKurasiBtn.addActionListener(e -> switchSubTab(TAB_KURASI));
        subTabBar.add(tabItemsBtn, "h 32!");
        subTabBar.add(tabSellersBtn, "h 32!");
        subTabBar.add(tabKurasiBtn, "h 32!");
        add(subTabBar, "growx, wrap");

        subContent.setOpaque(false);
        subContent.add(itemCatalogPanel, TAB_ITEMS);
        subContent.add(sellerPanel, TAB_SELLERS);
        subContent.add(kurasiLotPanel, TAB_KURASI);
        add(subContent, "grow");

        switchSubTab(TAB_ITEMS);
    }

    public void switchSubTab(String tabKey) {
        this.activeTab = tabKey;
        subCards.show(subContent, tabKey);

        styleSubTab(tabItemsBtn, TAB_ITEMS.equals(tabKey));
        styleSubTab(tabSellersBtn, TAB_SELLERS.equals(tabKey));
        styleSubTab(tabKurasiBtn, TAB_KURASI.equals(tabKey));

        primaryActionBtn.setText(switch (tabKey) {
            case TAB_SELLERS -> "+ Tambah Seller";
            case TAB_KURASI -> "+ Kurasi Item Baru";
            default -> "+ Tambah Item";
        });
    }

    private void triggerPrimaryAction() {
        switch (activeTab) {
            case TAB_SELLERS -> sellerPanel.getAddButton().doClick();
            case TAB_KURASI -> kurasiLotPanel.getAddButton().doClick();
            default -> itemCatalogPanel.getAddButton().doClick();
        }
    }

    private void styleSubTab(JButton btn, boolean active) {
        btn.putClientProperty("JButton.buttonType", "roundRect");
        if (active) {
            btn.setBackground(ModernColors.SIDEBAR_BG);
            btn.setForeground(Color.WHITE);
            btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
        } else {
            btn.setBackground(Color.WHITE);
            btn.setForeground(ModernColors.TEXT_MUTED);
            btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        }
    }

    public void applyResponsiveLayout(int containerWidth) {
        itemCatalogPanel.applyResponsiveLayout(containerWidth);
        kurasiLotPanel.applyResponsiveLayout(containerWidth);
    }

    public ItemCatalogPanel getItemCatalogPanel() { return itemCatalogPanel; }
    public SellerPanel getSellerPanel() { return sellerPanel; }
    public KurasiLotPanel getKurasiLotPanel() { return kurasiLotPanel; }
}
