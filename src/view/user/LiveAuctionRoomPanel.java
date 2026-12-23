package view.user;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;

import model.BidEntry;
import model.UserLotItem;
import net.miginfocom.swing.MigLayout;
import view.ui.BadgeCellRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class LiveAuctionRoomPanel extends JPanel {
    private final JLabel timerBadgeLabel = new JLabel("15:00");
    private final JTextArea lotTitleArea = createWrapLabel(13.5f, Font.BOLD, ModernColors.TEXT_DARK);
    private final JLabel highestBidderLabel = new JLabel("Penawar tertinggi saat ini: -");
    private final JLabel highestBidPriceLabel = new JLabel("Rp 0");

    private final JTextField bidInputField = new JTextField(12);
    private final JButton plus50kBtn = new JButton("+Rp50rb");
    private final JButton plus100kBtn = new JButton("+Rp100rb");
    private final JButton sendBidBtn = new JButton("Kirim Bid");

    private final BidHistoryTableModel bidTableModel = new BidHistoryTableModel();
    private final JTable bidTable = new JTable(bidTableModel);

    private final JTextArea flashTitleArea = createWrapLabel(12.5f, Font.BOLD, ModernColors.TEXT_DARK);
    private final JLabel flashPriceLabel = new JLabel("Rp 0");
    private final StatusBadge flashStockBadge = new StatusBadge("Stok Live: 0",
            ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG);
    private final JButton flashBuyBtn = new JButton("Beli Sekarang");

    private final ScrollableListPanel tickerListPanel = new ScrollableListPanel();
    private final JPanel gridContainer = new JPanel();
    private final RoundedPanel leftColumnCard = new RoundedPanel(new MigLayout("fill, insets 16", "[grow, 0::]", "[]12[]12[]12[]8[grow]"),
            Color.WHITE, ModernColors.BORDER_LIGHT, 14);
    private final JPanel rightColumnPanel = new JPanel(new MigLayout("fillx, insets 0, wrap 1", "[grow, fill, 0::]", "[]14[grow]"));

    private UserLotItem activeAuctionLot;
    private UserLotItem featuredFlashSale;
    private int remainingSeconds = 15 * 60;
    private final Timer countdownTimer;
    private boolean compactMode = false;

    private Consumer<Long> onSubmitBid;
    private Consumer<UserLotItem> onBuyFeaturedFlashSale;
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
    private final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");

    public LiveAuctionRoomPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 16 20 14 20", "[grow]", "[grow]"));

        buildLeftColumn();
        buildRightColumn();

        gridContainer.setOpaque(false);
        rebuildGrid(false);
        add(gridContainer, "grow");

        countdownTimer = new Timer(1000, e -> tickCountdown());
        countdownTimer.start();
    }

    private static JTextArea createWrapLabel(float fontSize, int style, Color fg) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(null);
        area.setFont(area.getFont().deriveFont(style, fontSize));
        area.setForeground(fg);
        return area;
    }

    private void buildLeftColumn() {
        JPanel header = new JPanel(new MigLayout("fillx, insets 0", "[grow, 0::][]"));
        header.setOpaque(false);
        JLabel title = new JLabel("Papan Live Bidding (Realtime)");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        title.setForeground(ModernColors.TEXT_DARK);

        RoundedPanel timerPill = new RoundedPanel(new MigLayout("insets 4 10 4 10"),
                ModernColors.BADGE_RED_BG, null, 999);
        timerBadgeLabel.setForeground(ModernColors.BADGE_RED_FG);
        timerBadgeLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        timerPill.add(timerBadgeLabel);

        header.add(title, "left, wmin 0");
        header.add(timerPill, "right");
        leftColumnCard.add(header, "growx, wrap");

        // Active Lot Highlight Box
        RoundedPanel lotBox = new RoundedPanel(new MigLayout("fillx, insets 12 14 12 14", "[grow, 0::]12[]"),
                new Color(248, 250, 252), ModernColors.BORDER_LIGHT, 12);
        JPanel lotLeft = new JPanel(new MigLayout("insets 0, wrap 1", "[grow, fill, 0::]"));
        lotLeft.setOpaque(false);
        lotTitleArea.setText("Pilih Lot Live Auction dari Katalog");
        highestBidderLabel.setForeground(ModernColors.TEXT_MUTED);
        lotLeft.add(lotTitleArea, "growx, wmin 0");
        lotLeft.add(highestBidderLabel, "gaptop 3, wmin 0");

        JPanel lotRight = new JPanel(new MigLayout("insets 0, wrap 1", "[right]"));
        lotRight.setOpaque(false);
        JLabel topLbl = new JLabel("Bid Tertinggi");
        topLbl.setFont(topLbl.getFont().deriveFont(Font.PLAIN, 11f));
        topLbl.setForeground(ModernColors.TEXT_MUTED);
        highestBidPriceLabel.setFont(highestBidPriceLabel.getFont().deriveFont(Font.BOLD, 16.5f));
        highestBidPriceLabel.setForeground(ModernColors.PRIMARY);
        lotRight.add(topLbl, "right");
        lotRight.add(highestBidPriceLabel, "right");

        lotBox.add(lotLeft, "left, growx, wmin 0");
        lotBox.add(lotRight, "right");
        leftColumnCard.add(lotBox, "growx, wrap");

        // Input Nominal + Increment + Kirim Bid
        JPanel bidControl = new JPanel(new MigLayout("fillx, insets 0", "[grow, 0::][][][]"));
        bidControl.setOpaque(false);
        JLabel inputCaption = new JLabel("Nominal Penawaran Anda (IDR)");
        inputCaption.setFont(inputCaption.getFont().deriveFont(Font.BOLD, 12f));
        inputCaption.setForeground(ModernColors.TEXT_MUTED);

        plus50kBtn.addActionListener(e -> addIncrement(50_000));
        plus100kBtn.addActionListener(e -> addIncrement(100_000));
        sendBidBtn.setBackground(ModernColors.PRIMARY);
        sendBidBtn.setForeground(Color.WHITE);
        sendBidBtn.setFont(sendBidBtn.getFont().deriveFont(Font.BOLD, 12f));
        sendBidBtn.putClientProperty("JButton.buttonType", "roundRect");
        sendBidBtn.addActionListener(e -> submitBid());

        bidControl.add(inputCaption, "span 4, wrap");
        bidControl.add(bidInputField, "growx, wmin 90, h 34!");
        bidControl.add(plus50kBtn, "h 34!");
        bidControl.add(plus100kBtn, "h 34!");
        bidControl.add(sendBidBtn, "h 34!");
        leftColumnCard.add(bidControl, "growx, wrap");

        // Riwayat Bid Masuk Table
        JLabel historyTitle = new JLabel("Riwayat Bid Masuk");
        historyTitle.setFont(historyTitle.getFont().deriveFont(Font.BOLD, 13f));
        historyTitle.setForeground(ModernColors.TEXT_DARK);
        leftColumnCard.add(historyTitle, "wrap");

        bidTable.setRowHeight(34);
        bidTable.setShowHorizontalLines(true);
        bidTable.setShowVerticalLines(false);
        bidTable.setGridColor(ModernColors.BORDER_LIGHT);
        bidTable.setPreferredScrollableViewportSize(new Dimension(200, 170));
        bidTable.getTableHeader().setFont(bidTable.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        bidTable.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        bidTable.getTableHeader().setBackground(new Color(248, 250, 252));
        bidTable.getColumnModel().getColumn(3).setCellRenderer(new BadgeCellRenderer());

        JScrollPane sp = new JScrollPane(bidTable);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        leftColumnCard.add(sp, "grow");
    }

    private void buildRightColumn() {
        rightColumnPanel.setOpaque(false);

        RoundedPanel flashCard = new RoundedPanel(new MigLayout("fillx, insets 14, wrap 1", "[grow, fill, 0::]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 14);
        JLabel fHead = new JLabel("Flash Sale Utilitas");
        fHead.setFont(fHead.getFont().deriveFont(Font.BOLD, 14f));
        fHead.setForeground(ModernColors.TEXT_DARK);
        flashCard.add(fHead);

        RoundedPanel itemBox = new RoundedPanel(new MigLayout("fillx, insets 10 12 10 12", "[grow, 0::]8[]"),
                new Color(248, 250, 252), ModernColors.BORDER_LIGHT, 10);
        JPanel infoCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow, fill, 0::]"));
        infoCol.setOpaque(false);
        flashTitleArea.setText("Belum ada item Flash Sale");
        flashPriceLabel.setFont(flashPriceLabel.getFont().deriveFont(Font.BOLD, 12.5f));
        flashPriceLabel.setForeground(ModernColors.PRIMARY);
        infoCol.add(flashTitleArea, "growx, wmin 0");
        infoCol.add(flashPriceLabel, "gaptop 3");
        itemBox.add(infoCol, "left, growx, wmin 0");
        itemBox.add(flashStockBadge, "right, top");
        flashCard.add(itemBox, "gaptop 8, growx");

        flashBuyBtn.setBackground(new Color(21, 128, 61));
        flashBuyBtn.setForeground(Color.WHITE);
        flashBuyBtn.setFont(flashBuyBtn.getFont().deriveFont(Font.BOLD, 12f));
        flashBuyBtn.putClientProperty("JButton.buttonType", "roundRect");
        flashBuyBtn.addActionListener(e -> {
            if (featuredFlashSale != null && onBuyFeaturedFlashSale != null) {
                onBuyFeaturedFlashSale.accept(featuredFlashSale);
            }
        });
        flashCard.add(flashBuyBtn, "gaptop 8, h 32!, growx");
        rightColumnPanel.add(flashCard, "growx");

        // Live Activity Ticker
        RoundedPanel tickerCard = new RoundedPanel(new MigLayout("fill, insets 14", "[grow, 0::]", "[]8[grow]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 14);
        JPanel tHeader = new JPanel(new MigLayout("fillx, insets 0", "[grow, 0::][]"));
        tHeader.setOpaque(false);
        JLabel tHead = new JLabel("Live Activity Ticker");
        tHead.setFont(tHead.getFont().deriveFont(Font.BOLD, 14f));
        tHeader.add(tHead, "left, wmin 0");
        tHeader.add(new StatusBadge("• WS", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG), "right");
        tickerCard.add(tHeader, "growx, wrap");

        tickerListPanel.setBackground(Color.WHITE);
        tickerListPanel.setLayout(new MigLayout("fillx, insets 0, wrap 1", "[grow, fill, 0::]", "[]8"));
        JScrollPane tickerScroll = new JScrollPane(tickerListPanel);
        tickerScroll.setBorder(BorderFactory.createEmptyBorder());
        tickerScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        tickerScroll.getViewport().setBackground(Color.WHITE);
        tickerCard.add(tickerScroll, "grow");

        rightColumnPanel.add(tickerCard, "grow");
    }

    public void setCallbacks(Consumer<Long> onSubmitBid, Consumer<UserLotItem> onBuyFeaturedFlashSale) {
        this.onSubmitBid = onSubmitBid;
        this.onBuyFeaturedFlashSale = onBuyFeaturedFlashSale;
    }

    public void setActiveAuctionLot(UserLotItem lot, List<BidEntry> bids) {
        this.activeAuctionLot = lot;
        if (lot == null) {
            lotTitleArea.setText("Belum ada lot Live Auction dipilih");
            highestBidderLabel.setText("Penawar tertinggi saat ini: -");
            highestBidPriceLabel.setText("Rp 0");
            bidInputField.setText("");
            bidTableModel.setRows(new ArrayList<>());
            return;
        }
        lotTitleArea.setText("Lot #" + lot.getIdKurasiLot() + " • " + lot.getNamaItem());
        highestBidderLabel.setText("Penawar tertinggi saat ini: " + lot.getPemenangSementara());
        highestBidPriceLabel.setText(rupiahFormat.format(lot.getHargaSaatIni()));
        bidInputField.setText(String.valueOf(lot.getHargaSaatIni() + lot.getKelipatanBid()));
        bidTableModel.setRows(bids);
        remainingSeconds = 15 * 60;
    }

    public void updateBidFeed(long highestPrice, String winnerName, List<BidEntry> bids) {
        highestBidderLabel.setText("Penawar tertinggi saat ini: " + winnerName);
        highestBidPriceLabel.setText(rupiahFormat.format(highestPrice));
        if (!bidInputField.hasFocus()) {
            long increment = activeAuctionLot != null ? activeAuctionLot.getKelipatanBid() : 50_000L;
            bidInputField.setText(String.valueOf(highestPrice + increment));
        }
        bidTableModel.setRows(bids);
    }

    public void stopTimer() {
        countdownTimer.stop();
    }

    public void setFeaturedFlashSale(UserLotItem item) {
        this.featuredFlashSale = item;
        if (item == null) {
            flashTitleArea.setText("Stok Flash Sale habis");
            flashPriceLabel.setText("Rp 0");
            flashStockBadge.updateBadge("Stok Live: 0", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
            flashBuyBtn.setEnabled(false);
        } else {
            flashTitleArea.setText(item.getNamaItem());
            flashPriceLabel.setText(rupiahFormat.format(item.getHargaDasar()));
            flashStockBadge.updateBadge("Stok Live: " + item.getStok(), ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG);
            flashBuyBtn.setEnabled(item.getStok() > 0);
        }
    }

    public void pushActivityTicker(String eventTag, String description) {
        RoundedPanel entry = new RoundedPanel(new MigLayout("fillx, insets 8 10 8 10, wrap 2", "[grow, 0::][]"),
                new Color(248, 250, 252), ModernColors.BORDER_LIGHT, 8);
        JLabel tag = new JLabel(eventTag);
        tag.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        tag.setForeground("BID_MASUK".equals(eventTag) ? ModernColors.PRIMARY : ModernColors.BADGE_TEAL_FG);

        JLabel time = new JLabel(LocalTime.now().format(timeFmt));
        time.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        time.setForeground(ModernColors.TEXT_MUTED);

        JTextArea desc = createWrapLabel(11.5f, Font.PLAIN, ModernColors.TEXT_DARK);
        desc.setText(description);

        entry.add(tag, "left, wmin 0");
        entry.add(time, "right");
        entry.add(desc, "span 2, growx, wmin 0, gaptop 2");

        tickerListPanel.add(entry, 0);
        while (tickerListPanel.getComponentCount() > 15) {
            tickerListPanel.remove(tickerListPanel.getComponentCount() - 1);
        }
        tickerListPanel.revalidate();
        tickerListPanel.repaint();
    }

    private void addIncrement(long inc) {
        long base = activeAuctionLot != null ? activeAuctionLot.getHargaSaatIni() : 0;
        try {
            long cur = Long.parseLong(bidInputField.getText().trim());
            base = Math.max(base, cur);
        } catch (NumberFormatException ignored) {}
        bidInputField.setText(String.valueOf(base + inc));
    }

    private void submitBid() {
        if (onSubmitBid == null) return;
        try {
            long val = Long.parseLong(bidInputField.getText().trim());
            onSubmitBid.accept(val);
        } catch (NumberFormatException ex) {
            bidInputField.requestFocus();
        }
    }

    private void tickCountdown() {
        if (remainingSeconds > 0) remainingSeconds--;
        int m = remainingSeconds / 60;
        int s = remainingSeconds % 60;
        timerBadgeLabel.setText(String.format("%02d:%02d", m, s));
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 860;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildGrid(shouldCompact);
        }
    }

    private void rebuildGrid(boolean compact) {
        gridContainer.removeAll();
        if (compact) {
            gridContainer.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow, 0::]", "[grow][]"));
            gridContainer.add(leftColumnCard, "grow, wmin 0");
            gridContainer.add(rightColumnPanel, "growx, wmin 0");
        } else {
            gridContainer.setLayout(new MigLayout("fill, insets 0", "[60%, grow, 0::]14[40%, grow, 0::]", "[grow]"));
            gridContainer.add(leftColumnCard, "grow, wmin 0");
            gridContainer.add(rightColumnPanel, "grow, wmin 0");
        }
        gridContainer.revalidate();
        gridContainer.repaint();
    }

    public UserLotItem getActiveAuctionLot() { return activeAuctionLot; }

    private static class ScrollableListPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 80; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private class BidHistoryTableModel extends AbstractTableModel {
        private List<BidEntry> rows = new ArrayList<>();
        private final String[] cols = { "WAKTU", "BIDDER", "NOMINAL", "STATUS" };

        public void setRows(List<BidEntry> rows) {
            this.rows = rows != null ? rows : new ArrayList<>();
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int col) { return cols[col]; }

        @Override
        public Object getValueAt(int r, int c) {
            BidEntry b = rows.get(r);
            return switch (c) {
                case 0 -> b.getWaktuBid() != null && b.getWaktuBid().length() >= 19 ? b.getWaktuBid().substring(11, 19) : b.getWaktuBid();
                case 1 -> b.getNamaBidder();
                case 2 -> rupiahFormat.format(b.getNominalBid());
                case 3 -> b.getStatusBid();
                default -> null;
            };
        }
    }
}
