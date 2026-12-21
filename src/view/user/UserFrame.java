package view.user;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

import model.Bidder;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class UserFrame extends JFrame {
    public static final String CARD_CATALOG = "CATALOG";
    public static final String CARD_AUCTION_ROOM = "AUCTION_ROOM";
    public static final String CARD_FLASH_SALE = "FLASH_SALE";
    public static final String CARD_MUTASI = "MUTASI";
    public static final String CARD_TRANSAKSI = "TRANSAKSI";

    private static final int COMPACT_BREAKPOINT = 920;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JPanel sidebarPanel = new JPanel();
    private final JPanel topBarPanel = new JPanel();
    private final JPanel footerPanel = new JPanel();

    private final UserCatalogPanel catalogPanel = new UserCatalogPanel();
    private final LiveAuctionRoomPanel liveAuctionRoomPanel = new LiveAuctionRoomPanel();
    private final UserMutasiPanel mutasiPanel = new UserMutasiPanel();
    private final UserTransaksiPanel transaksiPanel = new UserTransaksiPanel();

    private final JLabel saldoTersediaLabel = new JLabel("Rp 0");
    private final JLabel saldoTertahanLabel = new JLabel("Rp 0");
    private final JButton topUpButton = new JButton("+ Top-Up");

    private final StatusBadge wsBadge = new StatusBadge("• WebSocket: Connecting...",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final StatusBadge roleBadge = new StatusBadge("• Role: Bidder",
            ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
    private final JButton logoutButton = new JButton("Logout / Ganti Role");
    private final JProgressBar progressBar = new JProgressBar();

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private String activeCard = CARD_CATALOG;
    private boolean isCompactNav = false;
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public UserFrame() {
        initializeUI();
        attachResponsiveListener();
    }

    private void initializeUI() {
        setTitle("ALOSAURUS — User & Bidder Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        topBarPanel.setBackground(Color.WHITE);
        topBarPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ModernColors.BORDER_LIGHT));
        topBarPanel.setLayout(new MigLayout("fillx, insets 8 20 8 20", "[][][grow][]"));
        topBarPanel.add(wsBadge);
        topBarPanel.add(roleBadge, "gapleft 8");
        topBarPanel.add(new JLabel(""), "growx");
        logoutButton.setBackground(Color.WHITE);
        logoutButton.setForeground(ModernColors.TEXT_DARK);
        logoutButton.setFont(logoutButton.getFont().deriveFont(Font.BOLD, 12f));
        topBarPanel.add(logoutButton, "h 30!");

        registerNav(CARD_CATALOG, "Katalog & Cari Item");
        registerNav(CARD_AUCTION_ROOM, "Live Auction Room");
        registerNav(CARD_FLASH_SALE, "Direct Flash Sale");
        registerNav(CARD_MUTASI, "Mutasi Escrow");
        registerNav(CARD_TRANSAKSI, "Riwayat Transaksi");

        contentPanel.setBackground(ModernColors.CANVAS_BG);
        contentPanel.add(catalogPanel, CARD_CATALOG);
        contentPanel.add(liveAuctionRoomPanel, CARD_AUCTION_ROOM);
        contentPanel.add(mutasiPanel, CARD_MUTASI);
        contentPanel.add(transaksiPanel, CARD_TRANSAKSI);

        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ModernColors.BORDER_LIGHT));
        footerPanel.setLayout(new MigLayout("fillx, insets 4 18 4 18", "[grow]"));
        progressBar.setStringPainted(true);
        progressBar.setString("Ready");
        footerPanel.add(progressBar, "growx, h 16!");

        // Sesuaikan ukuran frame agar selalu muat di layar & taskbar pengguna
        Rectangle screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int targetW = Math.min(1260, Math.max(800, screenBounds.width - 24));
        int targetH = Math.min(740, Math.max(580, screenBounds.height - 20));
        setMinimumSize(new Dimension(Math.min(740, screenBounds.width - 20), Math.min(540, screenBounds.height - 20)));
        setSize(targetW, targetH);

        boolean startCompact = targetW < COMPACT_BREAKPOINT;
        isCompactNav = startCompact;
        applyShellLayout(startCompact);
        showCard(CARD_CATALOG);

        setLocationRelativeTo(null);
        triggerLayoutAdaptation(targetW);
    }

    private void registerNav(String key, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.putClientProperty("JButton.buttonType", "roundRect");
        navButtons.put(key, btn);
    }

    private void attachResponsiveListener() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                triggerLayoutAdaptation(getWidth());
            }
        });
    }

    private void triggerLayoutAdaptation(int frameWidth) {
        boolean compact = frameWidth < COMPACT_BREAKPOINT;
        if (compact != isCompactNav) {
            isCompactNav = compact;
            applyShellLayout(compact);
        }
        int contentWidth = compact ? frameWidth : Math.max(420, frameWidth - 230);
        catalogPanel.applyResponsiveLayout(contentWidth);
        liveAuctionRoomPanel.applyResponsiveLayout(contentWidth);
    }

    private void applyShellLayout(boolean compact) {
        getContentPane().removeAll();
        sidebarPanel.removeAll();
        sidebarPanel.setBackground(ModernColors.SIDEBAR_BG);

        if (compact) {
            setLayout(new MigLayout("fill, insets 0", "[grow]", "[50!]0[76!]0[grow]0[26!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 6 12 6 12", "[][grow, fill]"));

            JPanel brandAndWallet = new JPanel(new MigLayout("insets 0, wrap 1"));
            brandAndWallet.setOpaque(false);
            JLabel brand = new JLabel("ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 13f));
            brandAndWallet.add(brand);
            brandAndWallet.add(topUpButton, "h 26!, gaptop 4");
            sidebarPanel.add(brandAndWallet, "gapright 8");

            JPanel navGrid = new JPanel(new MigLayout("fillx, wrap 3, insets 0, gap 4 4", "[grow, fill][grow, fill][grow, fill]"));
            navGrid.setOpaque(false);
            navButtons.values().forEach(btn -> {
                btn.setHorizontalAlignment(SwingConstants.CENTER);
                navGrid.add(btn, "h 28!");
            });
            sidebarPanel.add(navGrid, "growx");

            add(topBarPanel, "growx, wrap");
            add(sidebarPanel, "growx, wrap");
            add(contentPanel, "grow, wrap");
            add(footerPanel, "growx");
        } else {
            setLayout(new MigLayout("fill, insets 0", "[230!]0[grow]", "[50!]0[grow]0[26!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 16 14 14 14, wrap 1", "[grow, fill]",
                    "[]12[]14[]4[]4[]4[]4[]push"));

            JLabel brand = new JLabel("  ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 17f));
            sidebarPanel.add(brand, "gapbottom 2");

            RoundedPanel walletCard = new RoundedPanel(new MigLayout("fillx, insets 12 14 12 14, wrap 1", "[grow, fill]"),
                    ModernColors.SIDEBAR_CARD, ModernColors.SIDEBAR_BORDER, 10);

            JLabel sAvailLbl = new JLabel("Saldo Tersedia");
            sAvailLbl.setForeground(ModernColors.SIDEBAR_MUTED);
            sAvailLbl.setFont(sAvailLbl.getFont().deriveFont(Font.PLAIN, 11f));
            saldoTersediaLabel.setForeground(Color.WHITE);
            saldoTersediaLabel.setFont(saldoTersediaLabel.getFont().deriveFont(Font.BOLD, 15.5f));

            JLabel sHoldLbl = new JLabel("Saldo Tertahan");
            sHoldLbl.setForeground(ModernColors.SIDEBAR_MUTED);
            sHoldLbl.setFont(sHoldLbl.getFont().deriveFont(Font.PLAIN, 11f));
            saldoTertahanLabel.setForeground(ModernColors.SIDEBAR_TEXT);
            saldoTertahanLabel.setFont(saldoTertahanLabel.getFont().deriveFont(Font.BOLD, 13f));

            topUpButton.setBackground(ModernColors.PRIMARY);
            topUpButton.setForeground(Color.WHITE);
            topUpButton.setFont(topUpButton.getFont().deriveFont(Font.BOLD, 12f));
            topUpButton.putClientProperty("JButton.buttonType", "roundRect");

            walletCard.add(sAvailLbl);
            walletCard.add(saldoTersediaLabel, "gaptop 2");
            walletCard.add(new JSeparator(), "gaptop 6, gapbottom 6");
            walletCard.add(sHoldLbl);
            walletCard.add(saldoTertahanLabel, "gaptop 2");
            walletCard.add(topUpButton, "gaptop 10, h 32!");
            sidebarPanel.add(walletCard, "growx");

            navButtons.values().forEach(btn -> {
                btn.setHorizontalAlignment(SwingConstants.LEFT);
                sidebarPanel.add(btn, "h 36!");
            });

            add(sidebarPanel, "spany 3, growy");
            add(topBarPanel, "growx, wrap");
            add(contentPanel, "grow, wrap");
            add(footerPanel, "growx");
        }

        showCard(activeCard);
        revalidate();
        repaint();
    }

    public void showCard(String cardKey) {
        this.activeCard = cardKey;
        String realCard = CARD_FLASH_SALE.equals(cardKey) ? CARD_CATALOG : cardKey;
        cardLayout.show(contentPanel, realCard);

        navButtons.forEach((key, btn) -> {
            if (key.equals(cardKey)) {
                btn.setBackground(ModernColors.PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
            } else {
                btn.setBackground(ModernColors.SIDEBAR_BG);
                btn.setForeground(ModernColors.SIDEBAR_TEXT);
                btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
            }
        });
    }

    public void updateBidderInfo(Bidder bidder) {
        if (bidder == null) return;
        saldoTersediaLabel.setText(rupiahFormat.format(bidder.getSaldoTersedia()));
        saldoTertahanLabel.setText(rupiahFormat.format(bidder.getSaldoTertahan()));
        roleBadge.updateBadge("• Role: Bidder (" + bidder.getNamaBidder() + ")",
                ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
    }

    public void setWebSocketConnected(boolean connected) {
        if (connected) {
            wsBadge.updateBadge("• WebSocket: LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            wsBadge.updateBadge("• WebSocket: Offline", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
        }
    }

    public Map<String, JButton> getNavButtons() { return navButtons; }
    public UserCatalogPanel getCatalogPanel() { return catalogPanel; }
    public LiveAuctionRoomPanel getLiveAuctionRoomPanel() { return liveAuctionRoomPanel; }
    public UserMutasiPanel getMutasiPanel() { return mutasiPanel; }
    public UserTransaksiPanel getTransaksiPanel() { return transaksiPanel; }
    public JButton getTopUpButton() { return topUpButton; }
    public JButton getLogoutButton() { return logoutButton; }
    public JProgressBar getProgressBar() { return progressBar; }
}
