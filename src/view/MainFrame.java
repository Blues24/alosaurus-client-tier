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

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;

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
    public static final String CARD_LIVE_ESCROW = "LIVE_ESCROW";
    public static final String CARD_PENGATURAN_REPORT = "PENGATURAN_REPORT";

    private static final int COMPACT_BREAKPOINT = 960;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private final JPanel sidebarPanel = new JPanel();
    private final JPanel topBarPanel = new JPanel();
    private final JPanel footerPanel = new JPanel();

    private final MasterReferensiPanel masterReferensiPanel = new MasterReferensiPanel();
    private final CatalogSellerHubPanel catalogSellerHubPanel = new CatalogSellerHubPanel();
    private final LiveAktivitasPanel liveAktivitasPanel = new LiveAktivitasPanel();
    private final PengaturanReportPanel pengaturanReportPanel = new PengaturanReportPanel();

    private final Map<String, JButton> activeNavButtons = new LinkedHashMap<>();
    private final StatusBadge mysqlBadge = new StatusBadge("• MySQL: Checking...",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final StatusBadge apiBadge = new StatusBadge("• API: localhost:8081 (Go)",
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

    public MainFrame() {
        initializeUI();
        attachResponsiveListener();
        attachModul56Lifecycle();
    }

    private void initializeUI() {
        setTitle("ALOSAURUS — Admin Shell (Modul 1 & Modul 2)");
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

        JButton btnModul5 = createSidebarButton("5. Aktivitas Live & Escrow", true);
        btnModul5.addActionListener(e -> showCard(CARD_LIVE_ESCROW));
        activeNavButtons.put(CARD_LIVE_ESCROW, btnModul5);

        JButton btnModul6 = createSidebarButton("6. Pengaturan & Report", true);
        btnModul6.addActionListener(e -> showCard(CARD_PENGATURAN_REPORT));
        activeNavButtons.put(CARD_PENGATURAN_REPORT, btnModul6);

        // Content CardLayout
        contentPanel.setBackground(ModernColors.CANVAS_BG);
        contentPanel.add(masterReferensiPanel, CARD_REFERENSI);
        contentPanel.add(catalogSellerHubPanel, CARD_KATALOG_SELLER);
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
                int contentWidth = compact ? width : Math.max(460, width - 236);
                masterReferensiPanel.applyResponsiveLayout(contentWidth);
                catalogSellerHubPanel.applyResponsiveLayout(contentWidth);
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
            setLayout(new MigLayout("fill, insets 0", "[grow]", "[54!]0[46!]0[grow]0[28!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 8 16 8 16", "[][grow, fill][grow, fill][grow, fill][grow, fill]"));

            JLabel brand = new JLabel("ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 14f));
            sidebarPanel.add(brand, "gapright 12");

            activeNavButtons.values().forEach(btn -> {
                btn.setHorizontalAlignment(SwingConstants.CENTER);
                sidebarPanel.add(btn, "h 30!");
            });

            add(topBarPanel, "growx, wrap");
            add(sidebarPanel, "growx, wrap");
            add(contentPanel, "grow, wrap");
            add(footerPanel, "growx");
        } else {
            setLayout(new MigLayout("fill, insets 0", "[236!]0[grow]", "[54!]0[grow]0[28!]"));
            sidebarPanel.setLayout(new MigLayout("fillx, insets 18 14 14 14, wrap 1", "[grow, fill]",
                    "[]14[]18[]4[]4[]4[]4[]4[]push[]"));

            // Brand header
            JLabel brand = new JLabel("  ALOSAURUS");
            brand.setForeground(Color.WHITE);
            brand.setFont(brand.getFont().deriveFont(Font.BOLD, 17f));
            sidebarPanel.add(brand, "gapbottom 4");

            // Operator Card (Matching Screenshot 1 & 2)
            RoundedPanel opCard = new RoundedPanel(new MigLayout("fillx, insets 10 12 10 12, wrap 1", "[grow]"),
                    ModernColors.SIDEBAR_CARD, ModernColors.SIDEBAR_BORDER, 10);
            JLabel opName = new JLabel("Admin (Hasbi - 2503025)");
            opName.setForeground(Color.WHITE);
            opName.setFont(opName.getFont().deriveFont(Font.BOLD, 12f));
            JLabel opRole = new JLabel("Operator Session");
            opRole.setForeground(ModernColors.SIDEBAR_MUTED);
            opRole.setFont(opRole.getFont().deriveFont(Font.PLAIN, 11f));
            opCard.add(opName);
            opCard.add(opRole, "gaptop 2");
            sidebarPanel.add(opCard, "growx");

            // Active Modul 1 & 2
            activeNavButtons.values().forEach(btn -> btn.setHorizontalAlignment(SwingConstants.LEFT));
            sidebarPanel.add(activeNavButtons.get(CARD_REFERENSI), "h 38!");
            sidebarPanel.add(activeNavButtons.get(CARD_KATALOG_SELLER), "h 38!");

            // Visual disabled group slots matching the shared MainFrame shell
            sidebarPanel.add(createSidebarButton("3. User & Sesi Lelang", false), "h 34!");
            sidebarPanel.add(createSidebarButton("4. Transaksi & Pajak", false), "h 34!");

            // Active Modul 5 & 6
            sidebarPanel.add(activeNavButtons.get(CARD_LIVE_ESCROW), "h 38!");
            sidebarPanel.add(activeNavButtons.get(CARD_PENGATURAN_REPORT), "h 38!");

            // Bottom version text
            JLabel shellVer = new JLabel("FlatLaf Swing Shell • v2.4");
            shellVer.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            shellVer.setForeground(ModernColors.SIDEBAR_MUTED);
            sidebarPanel.add(shellVer, "gaptop 12");

            add(sidebarPanel, "spany 3, growy");
            add(topBarPanel, "growx, wrap");
            add(contentPanel, "grow, wrap");
            add(footerPanel, "growx");
        }

        showCard(activeCard);
        revalidate();
        repaint();
    }

    private void attachModul56Lifecycle() {
        logoutRoleButton.addActionListener(e -> liveAktivitasPanel.disconnectWebSocket());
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
        activeNavButtons.forEach((key, btn) -> {
            if (key.equals(cardKey)) {
                btn.setBackground(ModernColors.PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12.5f));
            } else {
                btn.setBackground(ModernColors.SIDEBAR_BG);
                btn.setForeground(ModernColors.SIDEBAR_TEXT);
                btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12.5f));
            }
        });
        if (CARD_LIVE_ESCROW.equals(cardKey) && !modul5Loaded) {
            modul5Loaded = true;
            liveAktivitasPanel.loadSemuaData();
        } else if (CARD_PENGATURAN_REPORT.equals(cardKey) && !modul6Loaded) {
            modul6Loaded = true;
            pengaturanReportPanel.loadData();
        }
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
    public LiveAktivitasPanel getLiveAktivitasPanel() { return liveAktivitasPanel; }
    public PengaturanReportPanel getPengaturanReportPanel() { return pengaturanReportPanel; }
    public JButton getLogoutRoleButton() { return logoutRoleButton; }
    public JProgressBar getGlobalProgressBar() { return globalProgressBar; }
}
