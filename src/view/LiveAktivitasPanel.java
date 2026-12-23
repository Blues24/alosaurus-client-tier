package view;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

import com.google.gson.JsonObject;

import config.Modul34Config;
import api.Modul56ApiClient;
import controller.LiveAktivitasController;
import model.KlaimFlashSale;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

public class LiveAktivitasPanel extends JPanel {
    private static final String DEFAULT_WS_URL = Modul34Config.WS_URL;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String TAB_BID = "BID";
    private static final String TAB_KLAIM = "KLAIM";
    private static final String TAB_NOTIF = "NOTIF";
    private static final String TAB_ESCROW = "ESCROW";

    private final LiveAktivitasController controller;
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    private final StatusBadge wsStatusBadge = new StatusBadge("• WS: Offline",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final JButton btnToggleWs = new JButton("Hubungkan WS");
    private final JButton btnRefresh = new JButton("Refresh Data");
    private boolean wsConnected = false;

    private final JPanel summaryGrid = new JPanel();
    private final JLabel lblCountBid = new JLabel("0");
    private final JLabel lblCountKlaim = new JLabel("0");
    private final JLabel lblCountNotif = new JLabel("0");
    private final JLabel lblCountEscrow = new JLabel("0");

    private final JButton tabBidBtn = new JButton("Riwayat Bid (Live)");
    private final JButton tabKlaimBtn = new JButton("Klaim Flash Sale");
    private final JButton tabNotifBtn = new JButton("Notifikasi Live");
    private final JButton tabEscrowBtn = new JButton("Mutasi Escrow");

    private final CardLayout subCards = new CardLayout();
    private final JPanel subContent = new JPanel(subCards);

    private final DefaultTableModel modelBid;
    private final DefaultTableModel modelKlaim;
    private final DefaultTableModel modelNotif;
    private final DefaultTableModel modelEscrow;

    private final JTextField txtSesiId = new JTextField("1", 6);
    private final JTextField txtBidderId = new JTextField("1", 6);
    private final JTextField txtNominalBid = new JTextField("1000000", 12);
    private final JButton btnKirimBid = new JButton("Kirim Bid");

    private final JLabel lblStatusInfo = new JLabel("Siap. Klik \"Refresh Data\" untuk memuat dari API Go (" + Modul34Config.API_BASE_URL + ").");
    private boolean compactMode = false;

    public LiveAktivitasPanel() {
        this(new Modul56ApiClient());
    }

    public LiveAktivitasPanel(Modul56ApiClient apiClient) {
        this.controller = new LiveAktivitasController(apiClient);
        this.rupiahFormat.setMaximumFractionDigits(0);

        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 16 24 12 24", "[grow]", "[]10[]10[]8[grow]8[]"));

        // Header Row (matching Modul 1 & 2)
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("5. Aktivitas Live & Escrow");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Pantau riwayat bid realtime, klaim flash sale, notifikasi live, dan mutasi saldo escrow.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        styleOutlineButton(btnRefresh);
        stylePrimaryButton(btnToggleWs);
        btnToggleWs.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRefresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel rightControls = new JPanel(new MigLayout("insets 0", "[]8[]8[]"));
        rightControls.setOpaque(false);
        rightControls.add(wsStatusBadge);
        rightControls.add(btnRefresh, "h 36!");
        rightControls.add(btnToggleWs, "h 36!");

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(rightControls, "right");
        add(headerRow, "growx, wrap");

        // Summary KPI Cards Row (real row counts, clickable to jump tabs)
        summaryGrid.setOpaque(false);
        rebuildSummaryGrid(false);
        add(summaryGrid, "growx, wrap");

        // Sub-module pill switcher (matching CatalogSellerHubPanel)
        JPanel subTabBar = new JPanel(new MigLayout("insets 0", "[]8[]8[]8[]"));
        subTabBar.setOpaque(false);
        tabBidBtn.addActionListener(e -> switchTab(TAB_BID));
        tabKlaimBtn.addActionListener(e -> switchTab(TAB_KLAIM));
        tabNotifBtn.addActionListener(e -> switchTab(TAB_NOTIF));
        tabEscrowBtn.addActionListener(e -> switchTab(TAB_ESCROW));
        subTabBar.add(tabBidBtn, "h 32!");
        subTabBar.add(tabKlaimBtn, "h 32!");
        subTabBar.add(tabNotifBtn, "h 32!");
        subTabBar.add(tabEscrowBtn, "h 32!");
        add(subTabBar, "growx, wrap");

        // Table Models
        modelBid = createReadOnlyModel("ID BID", "ID SESI", "ID BIDDER", "NOMINAL BID", "STATUS", "WAKTU BID");
        modelKlaim = createReadOnlyModel("ID KLAIM", "ID ITEM", "ID BIDDER", "QTY", "HARGA KLAIM", "STATUS", "WAKTU");
        modelNotif = createReadOnlyModel("ID NOTIF", "JENIS EVENT", "PESAN", "TARGET BIDDER", "STATUS", "WAKTU");
        modelEscrow = createReadOnlyModel("ID MUTASI", "ID BIDDER", "JENIS", "NOMINAL", "SALDO AKHIR", "KETERANGAN", "WAKTU");

        subContent.setOpaque(false);
        subContent.add(buildTableCard("Riwayat Bid Live", "BID", modelBid, 4, 3, buildBidTestForm()), TAB_BID);
        subContent.add(buildTableCard("Klaim Flash Sale", "KLM", modelKlaim, 5, 4, null), TAB_KLAIM);
        subContent.add(buildTableCard("Notifikasi Live", "NTF", modelNotif, 4, -1, null), TAB_NOTIF);
        subContent.add(buildTableCard("Mutasi Saldo Escrow", "ESC", modelEscrow, 2, 3, 4, null), TAB_ESCROW);
        add(subContent, "grow, push, wmin 0, hmin 0, wrap");

        // Inline status footer (no popup spam when backend offline)
        RoundedPanel statusBar = new RoundedPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow][]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        lblStatusInfo.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        lblStatusInfo.setForeground(ModernColors.TEXT_MUTED);
        JLabel endpointHint = new JLabel("API: " + apiClientHint());
        endpointHint.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        endpointHint.setForeground(ModernColors.TEXT_MUTED);
        statusBar.add(lblStatusInfo, "left, growx");
        statusBar.add(endpointHint, "right");
        add(statusBar, "growx");

        // Actions
        btnToggleWs.addActionListener(e -> toggleWebSocket());
        btnRefresh.addActionListener(e -> loadSemuaData());

        switchTab(TAB_BID);
        updateSummaryCounts();
    }

    private String apiClientHint() {
        return controller.getApiBaseUrl() + " | WS: " + DEFAULT_WS_URL;
    }

    private void rebuildSummaryGrid(boolean compact) {
        summaryGrid.removeAll();
        if (compact) {
            summaryGrid.setLayout(new MigLayout("fillx, insets 0, wrap 2", "[grow, fill]12[grow, fill]", "[]10[]"));
        } else {
            summaryGrid.setLayout(new MigLayout("fillx, insets 0", "[grow, fill]12[grow, fill]12[grow, fill]12[grow, fill]"));
        }
        summaryGrid.add(buildSummaryCard("Riwayat Bid", lblCountBid, "baris termuat", TAB_BID));
        summaryGrid.add(buildSummaryCard("Klaim Flash Sale", lblCountKlaim, "baris termuat", TAB_KLAIM));
        summaryGrid.add(buildSummaryCard("Notifikasi Live", lblCountNotif, "baris termuat", TAB_NOTIF));
        summaryGrid.add(buildSummaryCard("Mutasi Escrow", lblCountEscrow, "baris termuat", TAB_ESCROW));
        summaryGrid.revalidate();
        summaryGrid.repaint();
    }

    private JPanel buildSummaryCard(String label, JLabel valueLabel, String unit, String targetTab) {
        RoundedPanel card = new RoundedPanel(new MigLayout("fillx, insets 12 16 12 16, wrap 1", "[grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel title = new JLabel(label);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
        title.setForeground(ModernColors.TEXT_MUTED);

        JPanel valRow = new JPanel(new MigLayout("insets 0", "[]6[]"));
        valRow.setOpaque(false);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));
        valueLabel.setForeground(ModernColors.TEXT_DARK);
        JLabel unitLbl = new JLabel(unit);
        unitLbl.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        unitLbl.setForeground(ModernColors.TEXT_MUTED);
        valRow.add(valueLabel);
        valRow.add(unitLbl, "gaptop 5");

        card.add(title);
        card.add(valRow, "gaptop 2");
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                switchTab(targetTab);
            }
        });
        return card;
    }

    private JPanel buildTableCard(String cardTitle, String codePrefix, DefaultTableModel model,
                                  int badgeCol, int currencyCol, JPanel bottomPanel) {
        return buildTableCard(cardTitle, codePrefix, model, badgeCol, currencyCol, -1, bottomPanel);
    }

    private JPanel buildTableCard(String cardTitle, String codePrefix, DefaultTableModel model,
                                  int badgeCol, int currencyCol1, int currencyCol2, JPanel bottomPanel) {
        RoundedPanel card = new RoundedPanel(
                new MigLayout("fill, insets 14", "[grow]", bottomPanel != null ? "[]10[grow]10[]" : "[]10[grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

        JTable table = new JTable(model);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        styleModernTable(table, codePrefix, badgeCol, currencyCol1, currencyCol2);

        JLabel title = new JLabel(cardTitle);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        title.setForeground(ModernColors.TEXT_DARK);

        JTextField searchField = new JTextField(18);
        searchField.putClientProperty("JTextField.placeholderText", "Cari dalam tabel...");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filter(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filter(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filter(); }
            private void filter() {
                String q = searchField.getText().trim();
                if (q.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
                }
            }
        });

        JLabel lblRows = new JLabel("0 Baris");
        lblRows.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        lblRows.setForeground(ModernColors.TEXT_MUTED);
        model.addTableModelListener(e -> lblRows.setText(model.getRowCount() + " Baris"));

        JPanel head = new JPanel(new MigLayout("fillx, insets 0", "[grow][][]"));
        head.setOpaque(false);
        head.add(title, "left");
        head.add(searchField, "h 30!, gapright 10");
        head.add(lblRows, "right");
        card.add(head, "growx, wrap");

        table.setPreferredScrollableViewportSize(new java.awt.Dimension(0, 200));
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        card.add(sp, bottomPanel != null ? "grow, hmin 100, wmin 0, wrap" : "grow, hmin 100, wmin 0");

        if (bottomPanel != null) {
            card.add(bottomPanel, "growx");
        }
        return card;
    }

    private JPanel buildBidTestForm() {
        RoundedPanel form = new RoundedPanel(
                new MigLayout("fillx, insets 10 14 10 14", "[][][][][][][grow][]"),
                ModernColors.CANVAS_BG, ModernColors.BORDER_LIGHT, 10);

        JLabel formTitle = new JLabel("Tes Bid:");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 12f));
        formTitle.setForeground(ModernColors.TEXT_DARK);

        stylePrimaryButton(btnKirimBid);
        btnKirimBid.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnKirimBid.addActionListener(e -> kirimBidBaru());

        JLabel lblSesi = new JLabel("ID Sesi");
        lblSesi.setForeground(ModernColors.TEXT_MUTED);
        lblSesi.setLabelFor(txtSesiId);
        JLabel lblBidder = new JLabel("ID Bidder");
        lblBidder.setForeground(ModernColors.TEXT_MUTED);
        lblBidder.setLabelFor(txtBidderId);
        JLabel lblNominal = new JLabel("Nominal (Rp)");
        lblNominal.setForeground(ModernColors.TEXT_MUTED);
        lblNominal.setLabelFor(txtNominalBid);

        form.add(formTitle, "gapright 8");
        form.add(lblSesi, "gapright 4");
        form.add(txtSesiId, "w 64!, h 32!, gapright 10");
        form.add(lblBidder, "gapright 4");
        form.add(txtBidderId, "w 64!, h 32!, gapright 10");
        form.add(lblNominal, "gapright 4");
        form.add(txtNominalBid, "growx, h 32!, gapright 10");
        form.add(btnKirimBid, "h 34!");
        return form;
    }

    private void styleModernTable(JTable tbl, String codePrefix, int badgeCol, int currencyCol1, int currencyCol2) {
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl.setRowHeight(40);
        tbl.setShowHorizontalLines(true);
        tbl.setShowVerticalLines(false);
        tbl.setGridColor(ModernColors.BORDER_LIGHT);
        tbl.setBackground(Color.WHITE);
        tbl.getTableHeader().setFont(tbl.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        tbl.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        tbl.getTableHeader().setBackground(ModernColors.CANVAS_BG);
        tbl.getTableHeader().setReorderingAllowed(false);

        tbl.getColumnModel().getColumn(0).setPreferredWidth(92);
        tbl.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int id = value instanceof Number n ? n.intValue() : 0;
                lbl.setText(codePrefix + "-" + String.format("%03d", id));
                lbl.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
                if (!isSelected) {
                    lbl.setForeground(ModernColors.PRIMARY);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return lbl;
            }
        });

        TableCellRenderer currencyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (value instanceof Number n) {
                    lbl.setText(rupiahFormat.format(n.longValue()));
                }
                lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12f));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 10));
                return lbl;
            }
        };

        if (currencyCol1 >= 0 && currencyCol1 < tbl.getColumnCount()) {
            tbl.getColumnModel().getColumn(currencyCol1).setCellRenderer(currencyRenderer);
        }
        if (currencyCol2 >= 0 && currencyCol2 < tbl.getColumnCount()) {
            tbl.getColumnModel().getColumn(currencyCol2).setCellRenderer(currencyRenderer);
        }
        if (badgeCol >= 0 && badgeCol < tbl.getColumnCount()) {
            tbl.getColumnModel().getColumn(badgeCol).setPreferredWidth(115);
            tbl.getColumnModel().getColumn(badgeCol).setCellRenderer(createModul56BadgeRenderer());
        }
    }

    private TableCellRenderer createModul56BadgeRenderer() {
        return (table, value, isSelected, hasFocus, row, column) -> {
            JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 7));
            wrapper.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            String text = value != null ? value.toString() : "-";
            Color bg;
            Color fg;
            switch (text) {
                case "Tertinggi", "Berhasil", "TOPUP", "RELEASE", "Dibaca" -> {
                    bg = ModernColors.BADGE_GREEN_BG;
                    fg = ModernColors.BADGE_GREEN_FG;
                }
                case "HOLD", "Masuk", "Belum Dibaca" -> {
                    bg = ModernColors.BADGE_AMBER_BG;
                    fg = ModernColors.BADGE_AMBER_FG;
                }
                case "Tersalip", "Gagal", "Dibatalkan", "REFUND" -> {
                    bg = ModernColors.BADGE_RED_BG;
                    fg = ModernColors.BADGE_RED_FG;
                }
                default -> {
                    bg = ModernColors.BADGE_BLUE_BG;
                    fg = ModernColors.BADGE_BLUE_FG;
                }
            }
            wrapper.add(new StatusBadge(text, bg, fg));
            return wrapper;
        };
    }

    private void switchTab(String tabKey) {
        subCards.show(subContent, tabKey);
        styleSubTab(tabBidBtn, TAB_BID.equals(tabKey));
        styleSubTab(tabKlaimBtn, TAB_KLAIM.equals(tabKey));
        styleSubTab(tabNotifBtn, TAB_NOTIF.equals(tabKey));
        styleSubTab(tabEscrowBtn, TAB_ESCROW.equals(tabKey));
    }

    private void styleSubTab(JButton btn, boolean active) {
        btn.putClientProperty("JButton.buttonType", "roundRect");
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    private DefaultTableModel createReadOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void updateSummaryCounts() {
        lblCountBid.setText(String.valueOf(modelBid.getRowCount()));
        lblCountKlaim.setText(String.valueOf(modelKlaim.getRowCount()));
        lblCountNotif.setText(String.valueOf(modelNotif.getRowCount()));
        lblCountEscrow.setText(String.valueOf(modelEscrow.getRowCount()));
    }

    private void toggleWebSocket() {
        if (wsConnected) {
            controller.disconnectWebSocket();
            wsConnected = false;
            wsStatusBadge.updateBadge("• WS: Offline", ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
            btnToggleWs.setText("Hubungkan WS");
            setStatus("WebSocket diputuskan.", false);
            return;
        }
        connectWebSocket();
    }

    public void disconnectWebSocket() {
        controller.disconnectWebSocket();
        wsConnected = false;
    }

    private void connectWebSocket() {
        wsStatusBadge.updateBadge("• WS: Connecting...", ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
        controller.connectWebSocket(DEFAULT_WS_URL, new LiveAktivitasController.EventListener() {
            @Override
            public void onConnected() {
                wsConnected = true;
                wsStatusBadge.updateBadge("• WS: LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
                btnToggleWs.setText("Putuskan WS");
                setStatus("WebSocket terhubung ke " + DEFAULT_WS_URL, false);
            }

            @Override
            public void onDisconnected(String reason) {
                wsConnected = false;
                wsStatusBadge.updateBadge("• WS: Offline", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
                btnToggleWs.setText("Hubungkan WS");
                setStatus("WebSocket terputus" + (reason != null && !reason.isBlank() ? ": " + reason : "."), false);
            }

            @Override
            public void onEvent(String eventType, JsonObject payload) {
                String now = LocalDateTime.now().format(FMT);
                if ("bid_baru".equals(eventType)) {
                    modelBid.insertRow(0, new Object[] {
                            getInt(payload, "id_riwayat_bid"),
                            getInt(payload, "id_sesi_lelang"),
                            getInt(payload, "id_bidder"),
                            getLong(payload, "nominal_bid"),
                            getStr(payload, "status_bid", "Masuk"),
                            getStr(payload, "waktu_bid", now)
                    });
                } else if ("klaim_flash_sale".equals(eventType)) {
                    modelKlaim.insertRow(0, new Object[] {
                            getInt(payload, "id_klaim"),
                            getInt(payload, "id_item"),
                            getInt(payload, "id_bidder"),
                            getInt(payload, "jumlah_klaim"),
                            getLong(payload, "harga_klaim"),
                            getStr(payload, "status_klaim", "Berhasil"),
                            getStr(payload, "waktu_klaim", now)
                    });
                } else {
                    modelNotif.insertRow(0, new Object[] {
                            getInt(payload, "id_notifikasi"),
                            eventType,
                            getStr(payload, "pesan", payload.toString()),
                            getStr(payload, "target_bidder", "Semua"),
                            getStr(payload, "status_baca", "Belum Dibaca"),
                            getStr(payload, "waktu_kirim", now)
                    });
                }
                updateSummaryCounts();
                setStatus("Event masuk [" + now + "]: " + eventType, false);
            }

            @Override
            public void onError(String message) {
                wsConnected = false;
                wsStatusBadge.updateBadge("• WS: Error", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
                btnToggleWs.setText("Hubungkan WS");
                setStatus("WebSocket gagal: " + (message != null ? message : "server tidak merespons"), true);
            }
        });
    }

    public void loadSemuaData() {
        btnRefresh.setEnabled(false);
        setStatus("Memuat data Modul 5 dari server...", false);
        AtomicInteger pending = new AtomicInteger(4);
        AtomicInteger errors = new AtomicInteger(0);

        Runnable checkDone = () -> {
            if (pending.decrementAndGet() == 0) {
                btnRefresh.setEnabled(true);
                updateSummaryCounts();
                if (errors.get() > 0) {
                    setStatus("Sebagian data gagal dimuat (" + errors.get() + "/4 endpoint). Pastikan alosaurus-go aktif.", true);
                } else {
                    int total = modelBid.getRowCount() + modelKlaim.getRowCount()
                            + modelNotif.getRowCount() + modelEscrow.getRowCount();
                    setStatus("Data Modul 5 selesai dimuat (" + total + " total baris).", false);
                }
            }
        };

        controller.loadRiwayatBid(100, list -> {
            modelBid.setRowCount(0);
            for (RiwayatBid b : list) {
                modelBid.addRow(new Object[] {
                        b.getIdRiwayatBid(), b.getIdSesiLelang(), b.getIdBidder(),
                        b.getNominalBid(), b.getStatusBid(), b.getWaktuBid()
                });
            }
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });

        controller.loadKlaimFlashSale(100, list -> {
            modelKlaim.setRowCount(0);
            for (KlaimFlashSale k : list) {
                modelKlaim.addRow(new Object[] {
                        k.getIdKlaim(), k.getIdItem(), k.getIdBidder(),
                        k.getJumlahKlaim(), k.getHargaKlaim(), k.getStatusKlaim(), k.getWaktuKlaim()
                });
            }
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });

        controller.loadNotifikasiLive(100, list -> {
            modelNotif.setRowCount(0);
            for (NotifikasiLive n : list) {
                modelNotif.addRow(new Object[] {
                        n.getIdNotifikasi(), n.getJenisEvent(), n.getPesan(),
                        n.getTargetBidder() != null ? n.getTargetBidder() : "Semua",
                        n.getStatusBaca(), n.getWaktuKirim()
                });
            }
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });

        controller.loadMutasiEscrow(100, list -> {
            modelEscrow.setRowCount(0);
            for (MutasiEscrow m : list) {
                modelEscrow.addRow(new Object[] {
                        m.getIdMutasi(), m.getIdBidder(), m.getJenisMutasi(),
                        m.getNominal(), m.getSaldoAkhir(), m.getKeterangan(), m.getWaktuMutasi()
                });
            }
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });
    }

    private void kirimBidBaru() {
        try {
            int sesiId = Integer.parseInt(txtSesiId.getText().trim());
            int bidderId = Integer.parseInt(txtBidderId.getText().trim());
            long nominal = Long.parseLong(txtNominalBid.getText().trim());
            if (sesiId <= 0 || bidderId <= 0 || nominal <= 0) {
                showError("ID Sesi, ID Bidder, dan Nominal harus lebih besar dari 0.");
                return;
            }
            btnKirimBid.setEnabled(false);
            setStatus("Mengirim bid baru...", false);
            RiwayatBid bid = new RiwayatBid(0, sesiId, bidderId, nominal, "Tertinggi", LocalDateTime.now().format(FMT));
            controller.kirimBid(bid, saved -> {
                btnKirimBid.setEnabled(true);
                setStatus("Bid berhasil dikirim.", false);
                JOptionPane.showMessageDialog(this, "Bid berhasil dikirim!");
                loadSemuaData();
            }, err -> {
                btnKirimBid.setEnabled(true);
                setStatus("Gagal mengirim bid: " + err.getMessage(), true);
                showError("Gagal mengirim bid: " + err.getMessage());
            });
        } catch (NumberFormatException ex) {
            showError("Pastikan ID Sesi, ID Bidder, dan Nominal berupa angka.");
        }
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 880;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildSummaryGrid(shouldCompact);
        }
    }

    private void setStatus(String text, boolean isError) {
        lblStatusInfo.setText(text);
        lblStatusInfo.setForeground(isError ? ModernColors.BADGE_RED_FG : ModernColors.TEXT_MUTED);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private int getInt(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsInt() : 0;
    }

    private long getLong(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsLong() : 0L;
    }

    private String getStr(JsonObject o, String k, String def) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def;
    }
}
