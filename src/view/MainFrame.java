package view;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;

import config.Modul34Config;
import net.miginfocom.swing.MigLayout;
import view.panel.CatalogSellerHubPanel;
import view.panel.ItemCatalogPanel;
import view.panel.KurasiLotPanel;
import view.panel.MasterReferensiPanel;
import view.panel.SellerPanel;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class MainFrame extends JFrame {
    public static final String CARD_REFERENSI = "REFERENSI";
    public static final String CARD_KATALOG_SELLER = "KATALOG_SELLER";
    public static final String CARD_USER_SESI = "USER_SESI";
    public static final String CARD_TRANSAKSI_PAJAK = "TRANSAKSI_PAJAK";
    public static final String CARD_LIVE_ESCROW = "LIVE_ESCROW";
    public static final String CARD_PENGATURAN_REPORT = "PENGATURAN_REPORT";

    private static final int COMPACT_BREAKPOINT = 960;
    private static final int SIDEBAR_WIDTH = 256;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private final JPanel sidebarPanel = new JPanel();
    private final JPanel topBarPanel = new JPanel();
    private final JPanel footerPanel = new JPanel();

    private final MasterReferensiPanel masterReferensiPanel = new MasterReferensiPanel();
    private final CatalogSellerHubPanel catalogSellerHubPanel = new CatalogSellerHubPanel();
    private final BidderPanel bidderPanel = new BidderPanel();
    private final SesiLelangPanel sesiLelangPanel = new SesiLelangPanel();
    private final JTabbedPane userSesiTabs = new JTabbedPane();
    private final TransaksiPajakPanel transaksiPajakPanel = new TransaksiPajakPanel();
    private final LiveAktivitasPanel liveAktivitasPanel = new LiveAktivitasPanel();
    private final PengaturanReportPanel pengaturanReportPanel = new PengaturanReportPanel();

    private final Map<String, JButton> activeNavButtons = new LinkedHashMap<>();
    private final StatusBadge mysqlBadge = new StatusBadge("• MySQL: Checking...",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final StatusBadge apiBadge = new StatusBadge(
            "• API: " + Modul34Config.API_BASE_URL.replaceFirst("^https?://", "") + " (Go)",
            ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
    private final StatusBadge wsBadge = new StatusBadge("• WebSocket: Connecting...",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);

    private final JButton logoutRoleButton = new JButton("Logout / Ganti Role");
    private final JProgressBar globalProgressBar = new JProgressBar();
    private final JLabel lastSyncLabel = new JLabel("Realtime: Menunggu event");
    private String activeCard = CARD_REFERENSI;
    private boolean isCompactNav = false;
    private boolean modul5Loaded = false;
    private boolean modul6Loaded = false;
    private Consumer<String> onCardOpened;

    public MainFrame() {
        initializeUI();
        attachResponsiveListener();
        attachModul56Lifecycle();
    }

    private void initializeUI() {
        setTitle("ALOSAURUS — Admin Shell (Modul 1–6)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Top Bar (Matching Screenshot 1 & 2)
        topBarPanel.setBackground(Color.WHITE);
        topBarPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ModernColors.BORDER_LIGHT));
        topBarPanel.setLayout(new MigLayout("fillx, insets 10 24 10 24", "[][][][grow][]"));
        topBarPanel.add(mysqlBadge);
        topBarPanel.add(apiBadge, "gapleft 6");
        topBarPanel.add(wsBadge, "gapleft 6");
        topBarPanel.add(new JLabel(""), "growx");

        logoutRoleButton.setBackground(Color.WHITE);
        logoutRoleButton.setForeground(ModernColors.TEXT_DARK);
        logoutRoleButton.setFont(logoutRoleButton.getFont().deriveFont(Font.BOLD, 12f));
        topBarPanel.add(logoutRoleButton, "h 32!");

        // Active Navigation Buttons
        JButton btnModul1 = createSidebarButton("1. Master & Referensi", true);
        btnModul1.addActionListener(e -> showCard(CARD_REFERENSI));
        activeNavButtons.put(CARD_REFERENSI, btnModul1);

        JButton btnModul2 = createSidebarButton("2. Katalog & Seller", true);
        btnModul2.addActionListener(e -> showCard(CARD_KATALOG_SELLER));
        activeNavButtons.put(CARD_KATALOG_SELLER, btnModul2);

        JButton btnModul3 = createSidebarButton("3. User & Sesi Lelang", true);
        btnModul3.addActionListener(e -> showCard(CARD_USER_SESI));
        activeNavButtons.put(CARD_USER_SESI, btnModul3);

        JButton btnModul4 = createSidebarButton("4. Transaksi & Pajak", true);
        btnModul4.addActionListener(e -> showCard(CARD_TRANSAKSI_PAJAK));
        activeNavButtons.put(CARD_TRANSAKSI_PAJAK, btnModul4);

        JButton btnModul5 = createSidebarButton("5. Aktivitas Live & Escrow", true);
        btnModul5.addActionListener(e -> showCard(CARD_LIVE_ESCROW));
        activeNavButtons.put(CARD_LIVE_ESCROW, btnModul5);

        JButton btnModul6 = createSidebarButton("6. Pengaturan & Report", true);
        btnModul6.addActionListener(e -> showCard(CARD_PENGATURAN_REPORT));
        activeNavButtons.put(CARD_PENGATURAN_REPORT, btnModul6);

        userSesiTabs.addTab("Akun Bidder", bidderPanel);
        userSesiTabs.addTab("Sesi Lelang", sesiLelangPanel);

        // Content CardLayout
        contentPanel.setBackground(ModernColors.CANVAS_BG);
        contentPanel.add(masterReferensiPanel, CARD_REFERENSI);
        contentPanel.add(catalogSellerHubPanel, CARD_KATALOG_SELLER);
        contentPanel.add(userSesiTabs, CARD_USER_SESI);
        contentPanel.add(transaksiPajakPanel, CARD_TRANSAKSI_PAJAK);
        contentPanel.add(liveAktivitasPanel, CARD_LIVE_ESCROW);
        contentPanel.add(pengaturanReportPanel, CARD_PENGATURAN_REPORT);

        // Footer Progress + Sync Bar
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ModernColors.BORDER_LIGHT));
        footerPanel.setLayout(new MigLayout("fillx, insets 4 20 4 20", "[grow][]"));
        globalProgressBar.setStringPainted(true);
        globalProgressBar.setString("Ready");
        lastSyncLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        lastSyncLabel.setForeground(ModernColors.TEXT_MUTED);
        footerPanel.add(globalProgressBar, "growx, h 16!");
        footerPanel.add(lastSyncLabel, "gapleft 14");

        applyShellLayout(false);
        showCard(CARD_REFERENSI);

        setMinimumSize(new Dimension(740, 540));
        java.awt.Rectangle screenBounds = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1260, Math.max(800, screenBounds.width - 24)),
                Math.min(740, Math.max(580, screenBounds.height - 20)));
        setLocationRelativeTo(null);
    }

    private JButton createSidebarButton(String label, boolean enabled) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.putClientProperty("JButton.buttonType", "roundRect");
        btn.setEnabled(enabled);
        if (!enabled) {
            btn.setContentAreaFilled(false);
            btn.setOpaque(false);
            btn.setForeground(ModernColors.SIDEBAR_MUTED);
            btn.setToolTipText("Modul dikerjakan oleh anggota kelompok lain");
        }
        return btn;
    }

    private void attachResponsiveListener() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int width = getWidth();
                boolean compact = width < COMPACT_BREAKPOINT;
                if (compact != isCompactNav) {
                    isCompactNav = compact;
                    applyShellLayout(compact);
                }
                int contentWidth = compact ? width : Math.max(460, width - SIDEBAR_WIDTH);
                masterReferensiPanel.applyResponsiveLayout(contentWidth);
                catalogSellerHubPanel.applyResponsiveLayout(contentWidth);
                bidderPanel.applyResponsiveLayout(contentWidth);
                sesiLelangPanel.applyResponsiveLayout(contentWidth);
                transaksiPajakPanel.applyResponsiveLayout(contentWidth);
                liveAktivitasPanel.applyResponsiveLayout(contentWidth);
                pengaturanReportPanel.applyResponsiveLayout(contentWidth);
            }
        });
    }

    private void applyShellLayout(boolean compact) {
        getContentPane().removeAll();
        sidebarPanel.removeAll();
        sidebarPanel.setBackground(ModernColors.SIDEBAR_BG);

        if (compact) {
            setLayout(new MigLayout("fill, insets 0", "[grow]", "[54!]0[78!]0[grow]0[28!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 6 12 6 12", "[pref!][grow, fill]"));

            JLabel brand = new JLabel("ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 14f));
            sidebarPanel.add(brand, "gapright 10");

            JPanel navGrid = new JPanel(new MigLayout(
                    "fillx, wrap 3, insets 0, gap 4 4",
                    "[sg nav, grow, fill][sg nav, grow, fill][sg nav, grow, fill]"));
            navGrid.setOpaque(false);
            activeNavButtons.values().forEach(btn -> {
                btn.setHorizontalAlignment(SwingConstants.CENTER);
                btn.setMargin(new java.awt.Insets(2, 4, 2, 4));
                navGrid.add(btn, "h 30!, wmin 0");
            });
            sidebarPanel.add(navGrid, "growx, wmin 0");

            add(topBarPanel, "growx, wmin 0, wrap");
            add(sidebarPanel, "growx, wmin 0, wrap");
            add(contentPanel, "grow, push, wmin 0, hmin 0, wrap");
            add(footerPanel, "growx, wmin 0");
        } else {
            setLayout(new MigLayout("fill, insets 0", "[" + SIDEBAR_WIDTH + "!]0[grow]", "[54!]0[grow]0[28!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 18 14 14 14, wrap 1", "[grow, fill]",
                    "[]14[]18[]6[]6[]6[]6[]6[]push[]"));

            // Brand header
            JLabel brand = new JLabel("  ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 17f));
            sidebarPanel.add(brand, "gapbottom 4");

            // Operator Card (Matching Screenshot 1 & 2)
            RoundedPanel opCard = new RoundedPanel(new MigLayout("fillx, insets 10 12 10 12, wrap 1", "[grow]"),
                    ModernColors.SIDEBAR_CARD, ModernColors.SIDEBAR_BORDER, 10);
            JLabel opName = new JLabel("Admin ALOSAURUS");
            opName.setForeground(Color.WHITE);
            opName.setFont(opName.getFont().deriveFont(Font.BOLD, 12f));
            JLabel opRole = new JLabel("Operator Session • Modul 1–6");
            opRole.setForeground(ModernColors.SIDEBAR_MUTED);
            opRole.setFont(opRole.getFont().deriveFont(Font.PLAIN, 11f));
            opCard.add(opName);
            opCard.add(opRole, "gaptop 2");
            sidebarPanel.add(opCard, "growx");

            // Active Modul 1-6
            activeNavButtons.values().forEach(btn -> {
                btn.setHorizontalAlignment(SwingConstants.LEFT);
                btn.setMargin(new java.awt.Insets(2, 14, 2, 14));
                sidebarPanel.add(btn, "h 38!");
            });

            // Bottom version text
            JLabel shellVer = new JLabel("FlatLaf Swing Shell • v2.4");
            shellVer.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            shellVer.setForeground(ModernColors.SIDEBAR_MUTED);
            sidebarPanel.add(shellVer, "gaptop 12");

            add(sidebarPanel, "spany 3, grow");
            add(topBarPanel, "growx, wmin 0, wrap");
            add(contentPanel, "grow, push, wmin 0, hmin 0, wrap");
            add(footerPanel, "growx, wmin 0");
        }

        showCard(activeCard);
        revalidate();
        repaint();
    }

    private void attachModul56Lifecycle() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                liveAktivitasPanel.disconnectWebSocket();
            }
        });
    }

    public void showCard(String cardKey) {
        this.activeCard = cardKey;
        cardLayout.show(contentPanel, cardKey);
        float navFontSize = isCompactNav ? 11f : 12f;
        activeNavButtons.forEach((key, btn) -> {
            if (key.equals(cardKey)) {
                btn.setBackground(ModernColors.PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setFont(btn.getFont().deriveFont(Font.BOLD, navFontSize));
            } else {
                btn.setBackground(ModernColors.SIDEBAR_BG);
                btn.setForeground(ModernColors.SIDEBAR_TEXT);
                btn.setFont(btn.getFont().deriveFont(Font.PLAIN, navFontSize));
            }
        });
        if (CARD_LIVE_ESCROW.equals(cardKey) && !modul5Loaded) {
            modul5Loaded = true;
            liveAktivitasPanel.loadSemuaData();
        } else if (CARD_PENGATURAN_REPORT.equals(cardKey) && !modul6Loaded) {
            modul6Loaded = true;
            pengaturanReportPanel.loadData();
        }
        if (onCardOpened != null) {
            onCardOpened.accept(cardKey);
        }
    }

    public void setOnCardOpened(Consumer<String> onCardOpened) {
        this.onCardOpened = onCardOpened;
    }

    public void setMysqlConnected(boolean connected) {
        if (connected) {
            mysqlBadge.updateBadge("• MySQL: Connected", ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG);
        } else {
            mysqlBadge.updateBadge("• MySQL: Disconnected", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
        }
    }

    public void setWebSocketConnected(boolean connected) {
        if (connected) {
            wsBadge.updateBadge("• WebSocket: LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            wsBadge.updateBadge("• WebSocket: Offline", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
        }
    }

    public void setLastRealtimeEvent(String text) {
        lastSyncLabel.setText(text);
    }

    public MasterReferensiPanel getMasterReferensiPanel() { return masterReferensiPanel; }
    public CatalogSellerHubPanel getCatalogSellerHubPanel() { return catalogSellerHubPanel; }
    public ItemCatalogPanel getItemCatalogPanel() { return catalogSellerHubPanel.getItemCatalogPanel(); }
    public SellerPanel getSellerPanel() { return catalogSellerHubPanel.getSellerPanel(); }
    public KurasiLotPanel getKurasiLotPanel() { return catalogSellerHubPanel.getKurasiLotPanel(); }
    public BidderPanel getBidderPanel() { return bidderPanel; }
    public SesiLelangPanel getSesiLelangPanel() { return sesiLelangPanel; }
    public TransaksiPajakPanel getTransaksiPajakPanel() { return transaksiPajakPanel; }
    public LiveAktivitasPanel getLiveAktivitasPanel() { return liveAktivitasPanel; }
    public PengaturanReportPanel getPengaturanReportPanel() { return pengaturanReportPanel; }
    public JButton getLogoutRoleButton() { return logoutRoleButton; }
    public JProgressBar getGlobalProgressBar() { return globalProgressBar; }
}
