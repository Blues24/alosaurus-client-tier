package view.user;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import model.UserLotItem;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class UserCatalogPanel extends JPanel {
    private final JTextField searchField = new JTextField(16);
    private final JButton filterAllBtn = new JButton("Semua");
    private final JButton filterAuctionBtn = new JButton("Live Auction");
    private final JButton filterFlashBtn = new JButton("Flash Sale");
    private final RoundedPanel searchBar = new RoundedPanel(Color.WHITE, ModernColors.BORDER_LIGHT, 12);

    private final ScrollableGridPanel cardGridPanel = new ScrollableGridPanel();
    private final JScrollPane cardScrollPane = new JScrollPane(cardGridPanel);
    private int currentCardCols = 4;
    private boolean compactSearch = false;

    private final JButton prevPageBtn = new JButton("<");
    private final JButton nextPageBtn = new JButton(">");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JLabel totalLabel = new JLabel("0 Item Tersedia");

    private String activeJalurFilter = "ALL";
    private List<UserLotItem> items = new ArrayList<>();
    private Consumer<UserLotItem> onEnterAuctionRoom;
    private Consumer<UserLotItem> onBuyFlashSale;
    private Consumer<String> onJalurFilterChanged;

    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public UserCatalogPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 16 20 12 20", "[grow]", "[]12[grow]8[]"));

        searchField.putClientProperty("JTextField.placeholderText", "Cari akun game, voucher utilitas, atau item langka...");
        searchField.setFont(searchField.getFont().deriveFont(Font.PLAIN, 13f));
        filterAllBtn.addActionListener(e -> selectJalur("ALL"));
        filterAuctionBtn.addActionListener(e -> selectJalur("Live Auction"));
        filterFlashBtn.addActionListener(e -> selectJalur("Direct Flash Sale"));

        rebuildSearchBar(false);
        add(searchBar, "growx, wrap");

        cardGridPanel.setBackground(ModernColors.CANVAS_BG);
        cardScrollPane.setBorder(BorderFactory.createEmptyBorder());
        cardScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        cardScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        cardScrollPane.getViewport().setBackground(ModernColors.CANVAS_BG);
        add(cardScrollPane, "grow, wrap");

        RoundedPanel pagingBar = new RoundedPanel(new MigLayout("fillx, insets 6 14 6 14", "[grow][][][][grow]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 10);
        pagingBar.add(totalLabel, "left");
        pagingBar.add(prevPageBtn);
        pagingBar.add(pageInfoLabel, "gapx 8");
        pagingBar.add(nextPageBtn, "wrap");
        add(pagingBar, "growx");

        updateFilterButtonStyles();
    }

    private void rebuildSearchBar(boolean compact) {
        searchBar.removeAll();
        JPanel pills = new JPanel(new MigLayout("insets 0", "[]6[]6[]"));
        pills.setOpaque(false);
        pills.add(filterAllBtn, "h 30!");
        pills.add(filterAuctionBtn, "h 30!");
        pills.add(filterFlashBtn, "h 30!");

        if (compact) {
            searchBar.setLayout(new MigLayout("fillx, wrap 1, insets 8 12 8 12", "[grow]"));
            searchBar.add(searchField, "growx, wmin 100, h 32!");
            searchBar.add(pills, "right, gaptop 4");
        } else {
            searchBar.setLayout(new MigLayout("fillx, insets 8 12 8 12", "[grow][]"));
            searchBar.add(searchField, "growx, wmin 140, h 32!");
            searchBar.add(pills, "gapleft 10");
        }
        searchBar.revalidate();
        searchBar.repaint();
    }

    public void setCallbacks(Consumer<UserLotItem> onEnterAuctionRoom,
                             Consumer<UserLotItem> onBuyFlashSale,
                             Consumer<String> onJalurFilterChanged) {
        this.onEnterAuctionRoom = onEnterAuctionRoom;
        this.onBuyFlashSale = onBuyFlashSale;
        this.onJalurFilterChanged = onJalurFilterChanged;
    }

    public void selectJalur(String jalur) {
        this.activeJalurFilter = jalur;
        updateFilterButtonStyles();
        if (onJalurFilterChanged != null) {
            onJalurFilterChanged.accept(jalur);
        }
    }

    private void updateFilterButtonStyles() {
        styleFilterPill(filterAllBtn, "ALL".equals(activeJalurFilter));
        styleFilterPill(filterAuctionBtn, "Live Auction".equals(activeJalurFilter));
        styleFilterPill(filterFlashBtn, "Direct Flash Sale".equals(activeJalurFilter));
    }

    private void styleFilterPill(JButton btn, boolean active) {
        btn.putClientProperty("JButton.buttonType", "roundRect");
        if (active) {
            btn.setBackground(ModernColors.PRIMARY);
            btn.setForeground(Color.WHITE);
            btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
        } else {
            btn.setBackground(Color.WHITE);
            btn.setForeground(ModernColors.TEXT_DARK);
            btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        }
    }

    public void renderCatalog(List<UserLotItem> list) {
        this.items = list != null ? list : new ArrayList<>();
        rebuildCards();
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompactSearch = containerWidth < 680;
        if (shouldCompactSearch != compactSearch) {
            compactSearch = shouldCompactSearch;
            rebuildSearchBar(shouldCompactSearch);
        }

        int cols = containerWidth >= 960 ? 4 : (containerWidth >= 700 ? 3 : (containerWidth >= 460 ? 2 : 1));
        if (cols != currentCardCols) {
            currentCardCols = cols;
            rebuildCards();
        }
    }

    private void rebuildCards() {
        cardGridPanel.removeAll();
        StringBuilder colSpec = new StringBuilder();
        for (int i = 0; i < currentCardCols; i++) {
            colSpec.append("[grow, fill, 0::]");
        }
        cardGridPanel.setLayout(new MigLayout("fillx, wrap " + currentCardCols + ", insets 2, gap 12 12", colSpec.toString()));

        if (items.isEmpty()) {
            JLabel empty = new JLabel("Tidak ada item aktif yang cocok dengan pencarian.", SwingConstants.CENTER);
            empty.setForeground(ModernColors.TEXT_MUTED);
            cardGridPanel.add(empty, "span, growx, h 120!");
        } else {
            for (UserLotItem item : items) {
                cardGridPanel.add(buildCard(item), "growx, wmin 0, top");
            }
        }
        cardGridPanel.revalidate();
        cardGridPanel.repaint();
    }

    private JPanel buildCard(UserLotItem item) {
        boolean isAuction = item.isLiveAuction();
        RoundedPanel card = new RoundedPanel(new MigLayout("fillx, insets 0, wrap 1", "[grow, fill, 0::]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 14);

        // Top clean banner
        RoundedPanel banner = new RoundedPanel(new MigLayout("fill, insets 8 10 8 10", "[grow, 0::][]"),
                new Color(248, 250, 252), null, 12);
        JLabel platLbl = new JLabel(item.getNamaPlatform() != null ? item.getNamaPlatform() : "Platform");
        platLbl.setFont(platLbl.getFont().deriveFont(Font.BOLD, 11f));
        platLbl.setForeground(ModernColors.TEXT_MUTED);
        StatusBadge rarBadge = StatusBadge.forSemantic(item.getNamaRarity());
        banner.add(platLbl, "left, top, wmin 0");
        banner.add(rarBadge, "right, top");
        card.add(banner, "h 68!, gap 6 6 6 0");

        JPanel body = new JPanel(new MigLayout("fillx, insets 8 12 12 12, wrap 1", "[grow, fill, 0::]"));
        body.setOpaque(false);

        JPanel topRow = new JPanel(new MigLayout("fillx, insets 0", "[grow, 0::][]"));
        topRow.setOpaque(false);

        JLabel tagLbl = new JLabel(isAuction ? ("LOT #" + item.getIdKurasiLot()) : "FLASH SALE");
        tagLbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        tagLbl.setForeground(isAuction ? ModernColors.PRIMARY : ModernColors.BADGE_GREEN_FG);

        StatusBadge rightBadge = isAuction
                ? new StatusBadge("LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG)
                : new StatusBadge("Stok: " + item.getStok(), ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG);

        topRow.add(tagLbl, "left, wmin 0");
        topRow.add(rightBadge, "right");
        body.add(topRow, "growx");

        JTextArea nameArea = new JTextArea(item.getNamaItem() != null ? item.getNamaItem() : "");
        nameArea.setEditable(false);
        nameArea.setFocusable(false);
        nameArea.setOpaque(false);
        nameArea.setLineWrap(true);
        nameArea.setWrapStyleWord(true);
        nameArea.setBorder(null);
        nameArea.setFont(getFont().deriveFont(Font.BOLD, 12.5f));
        nameArea.setForeground(ModernColors.TEXT_DARK);
        body.add(nameArea, "growx, wmin 0, h 38!, gaptop 6");

        long displayPrice = isAuction ? item.getHargaSaatIni() : item.getHargaDasar();
        JLabel priceLbl = new JLabel(rupiahFormat.format(displayPrice));
        priceLbl.setFont(priceLbl.getFont().deriveFont(Font.BOLD, 13.5f));
        priceLbl.setForeground(isAuction ? ModernColors.PRIMARY : ModernColors.BADGE_GREEN_FG);
        body.add(priceLbl, "growx, wmin 0, gaptop 4");

        JButton actionBtn = new JButton(isAuction ? "Masuk Room" : "Beli Sekarang");
        actionBtn.putClientProperty("JButton.buttonType", "roundRect");
        actionBtn.setFont(actionBtn.getFont().deriveFont(Font.BOLD, 12f));
        actionBtn.setForeground(Color.WHITE);
        actionBtn.setBackground(isAuction ? ModernColors.PRIMARY : new Color(21, 128, 61));
        actionBtn.addActionListener(e -> {
            if (isAuction && onEnterAuctionRoom != null) {
                onEnterAuctionRoom.accept(item);
            } else if (!isAuction && onBuyFlashSale != null) {
                onBuyFlashSale.accept(item);
            }
        });
        body.add(actionBtn, "growx, gaptop 8, h 32!");

        card.add(body, "growx");
        return card;
    }

    public JTextField getSearchField() { return searchField; }
    public JButton getPrevPageBtn() { return prevPageBtn; }
    public JButton getNextPageBtn() { return nextPageBtn; }
    public JLabel getPageInfoLabel() { return pageInfoLabel; }
    public JLabel getTotalLabel() { return totalLabel; }
    public String getActiveJalurFilter() { return activeJalurFilter; }

    private static class ScrollableGridPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
