package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;

import config.Modul34Config;
import model.Bidder;
import net.miginfocom.swing.MigLayout;
import util.RupiahFormatter;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

/**
 * Standalone JPanel Modul 3: Manajemen Bidder (500k rows paginated + sesi login & wallet aktif).
 * Mengikuti desain, warna, tipografi, dan pola MigLayout Modul 1–2.
 */
public class BidderPanel extends JPanel {
    private static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private final JButton loginButton = new JButton("Login / Ganti Sesi");
    private final JButton addButton = new JButton("+ Tambah Bidder");

    // Session & wallet strip
    private final JLabel activeBidderNameLabel = new JLabel("Belum Login (Tamu)");
    private final JLabel activeBidderEmailLabel = new JLabel("Klik \"Login / Ganti Sesi\" untuk autentikasi JWT (:8081)");
    private final StatusBadge activeRoleBadge = new StatusBadge("• Role: Tamu",
            ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
    private final StatusBadge wsStatusBadge = new StatusBadge("• WS: Offline",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final JLabel saldoTersediaLabel = new JLabel("Rp 0");
    private final JLabel saldoTertahanLabel = new JLabel("Rp 0");
    private final JButton refreshMeButton = new JButton("Refresh Profil");

    // Filter toolbar
    private final RoundedPanel filterPanel = new RoundedPanel(ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[] { "ALL", "Aktif", "Nonaktif", "Dibekukan" });
    private final JComboBox<String> roleFilter = new JComboBox<>(
            new String[] { "ALL", "bidder", "operator", "admin" });
    private final JButton searchButton = new JButton("Cari");
    private final JButton resetFilterButton = new JButton("Reset");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Hapus");

    // Table & empty state
    private final BidderTableModel tableModel = new BidderTableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel emptyStateLabel = new JLabel(
            "Belum ada data bidder yang dimuat. Gunakan pencarian atau tombol Refresh.",
            SwingConstants.CENTER);
    private final JProgressBar progressBar = new JProgressBar();

    // Pagination footer
    private final JLabel totalLabel = new JLabel("0 Total Bidder");
    private final JButton firstPageBtn = new JButton("<<");
    private final JButton prevPageBtn = new JButton("<");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JButton nextPageBtn = new JButton(">");
    private final JButton lastPageBtn = new JButton(">>");
    private final JComboBox<Integer> pageSizeCombo = new JComboBox<>(Modul34Config.PAGE_SIZE_OPTIONS);

    private boolean compactMode = false;
    private boolean operatorAllowed = false;
    private boolean mutationBusy = false;

    public BidderPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 24 28 18 28", "[grow]", "[]14[]12[]12[grow]10[]"));

        // Header Row (selaras MasterReferensiPanel & CatalogSellerHubPanel)
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("3. Manajemen Bidder & Akun");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Kelola akun bidder (500k rows terpaginasi), pantau saldo escrow, dan autentikasi sesi.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        styleOutlineButton(loginButton);
        stylePrimaryButton(addButton);

        JPanel headerActions = new JPanel(new MigLayout("insets 0", "[]8[]"));
        headerActions.setOpaque(false);
        headerActions.add(loginButton, "h 38!");
        headerActions.add(addButton, "h 38!");

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(headerActions, "right");
        add(headerRow, "growx, wrap");

        // Active session summary strip
        RoundedPanel sessionCard = new RoundedPanel(
                new MigLayout("fillx, insets 12 16 12 16", "[grow][][][][]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
        JPanel profileCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        profileCol.setOpaque(false);
        JPanel nameRow = new JPanel(new MigLayout("insets 0", "[]8[]8[]"));
        nameRow.setOpaque(false);
        activeBidderNameLabel.setFont(activeBidderNameLabel.getFont().deriveFont(Font.BOLD, 14f));
        activeBidderNameLabel.setForeground(ModernColors.TEXT_DARK);
        nameRow.add(activeBidderNameLabel);
        nameRow.add(activeRoleBadge);
        nameRow.add(wsStatusBadge);
        activeBidderEmailLabel.setFont(activeBidderEmailLabel.getFont().deriveFont(Font.PLAIN, 11.5f));
        activeBidderEmailLabel.setForeground(ModernColors.TEXT_MUTED);
        profileCol.add(nameRow);
        profileCol.add(activeBidderEmailLabel, "gaptop 2");

        saldoTersediaLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        saldoTersediaLabel.setForeground(ModernColors.BADGE_GREEN_FG);
        saldoTertahanLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        saldoTertahanLabel.setForeground(ModernColors.BADGE_AMBER_FG);
        styleOutlineButton(refreshMeButton);

        sessionCard.add(profileCol, "growx");
        sessionCard.add(buildWalletMiniStat("SALDO TERSEDIA", saldoTersediaLabel), "gapleft 16");
        sessionCard.add(buildWalletMiniStat("SALDO TERTAHAN", saldoTertahanLabel), "gapleft 16");
        sessionCard.add(refreshMeButton, "gapleft 16, h 32!");
        add(sessionCard, "growx, wrap");

        // Filter bar
        rebuildFilterBar(false);
        add(filterPanel, "growx, wrap");

        // Main table card
        RoundedPanel tableCard = new RoundedPanel(
                new MigLayout("fill, insets 12", "[grow]", "[]6[grow]4[]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

        JPanel tableHeader = new JPanel(new MigLayout("fillx, insets 0 2 2 2", "[grow][]"));
        tableHeader.setOpaque(false);
        JLabel tblTitle = new JLabel("Daftar Akun Bidder");
        tblTitle.setFont(tblTitle.getFont().deriveFont(Font.BOLD, 14.5f));
        tblTitle.setForeground(ModernColors.TEXT_DARK);
        progressBar.setIndeterminate(false);
        progressBar.setStringPainted(true);
        progressBar.setString("Siap");
        progressBar.setPreferredSize(new Dimension(210, 18));
        tableHeader.add(tblTitle, "left");
        tableHeader.add(progressBar, "right, h 18!, w 210!");
        tableCard.add(tableHeader, "growx, wrap");

        styleModernTable();
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, "grow, wrap");

        emptyStateLabel.setFont(emptyStateLabel.getFont().deriveFont(Font.PLAIN, 12f));
        emptyStateLabel.setForeground(ModernColors.TEXT_MUTED);
        emptyStateLabel.setVisible(false);
        tableCard.add(emptyStateLabel, "growx");
        add(tableCard, "grow, wrap");

        // Pagination footer
        pageSizeCombo.setSelectedItem(Modul34Config.DEFAULT_PAGE_SIZE);
        totalLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        totalLabel.setForeground(ModernColors.TEXT_MUTED);
        pageInfoLabel.setFont(pageInfoLabel.getFont().deriveFont(Font.BOLD, 12f));
        pageInfoLabel.setForeground(ModernColors.TEXT_DARK);

        RoundedPanel pagingBar = new RoundedPanel(
                new MigLayout("fillx, insets 8 14 8 14", "[grow][][][][][][][grow]"),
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

        // Accessible names
        searchField.getAccessibleContext().setAccessibleName("Cari nama, email, atau ID bidder");
        searchField.putClientProperty("JTextField.placeholderText", "Cari nama, email, atau ID...");
        statusFilter.getAccessibleContext().setAccessibleName("Filter status akun bidder");
        roleFilter.getAccessibleContext().setAccessibleName("Filter role bidder");
        table.getAccessibleContext().setAccessibleName("Tabel daftar bidder");
        setOperatorControlsEnabled(false);
    }

    private JPanel buildWalletMiniStat(String caption, JLabel valueLabel) {
        JPanel box = new JPanel(new MigLayout("insets 4 10 4 10, wrap 1", "[right]"));
        box.setBackground(ALT_ROW_BG);
        box.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        JLabel cap = new JLabel(caption);
        cap.setFont(cap.getFont().deriveFont(Font.BOLD, 10f));
        cap.setForeground(ModernColors.TEXT_MUTED);
        box.add(cap, "right");
        box.add(valueLabel, "right, gaptop 1");
        return box;
    }

    private void rebuildFilterBar(boolean compact) {
        filterPanel.removeAll();
        stylePrimaryButton(searchButton);
        styleOutlineButton(resetFilterButton);
        styleOutlineButton(refreshButton);
        styleOutlineButton(editButton);
        styleDangerButton(deleteButton);

        JLabel searchLbl = new JLabel("Cari Bidder:");
        searchLbl.setLabelFor(searchField);
        JLabel statusLbl = new JLabel("Status:");
        statusLbl.setLabelFor(statusFilter);
        JLabel roleLbl = new JLabel("Role:");
        roleLbl.setLabelFor(roleFilter);

        JPanel actions = new JPanel(new MigLayout("insets 0", "[]6[]6[]6[]"));
        actions.setOpaque(false);
        actions.add(resetFilterButton, "h 32!");
        actions.add(refreshButton, "h 32!");
        actions.add(editButton, "h 32!");
        actions.add(deleteButton, "h 32!");

        if (compact) {
            filterPanel.setLayout(new MigLayout("fillx, wrap 2, insets 10 14 10 14", "[][grow]"));
            filterPanel.add(searchLbl);
            JPanel searchRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
            searchRow.setOpaque(false);
            searchRow.add(searchField, "growx");
            searchRow.add(searchButton, "h 32!");
            filterPanel.add(searchRow, "growx");
            filterPanel.add(statusLbl);
            filterPanel.add(statusFilter, "growx");
            filterPanel.add(roleLbl);
            filterPanel.add(roleFilter, "growx");
            filterPanel.add(actions, "span 2, right");
        } else {
            filterPanel.setLayout(new MigLayout("fillx, insets 10 14 10 14", "[][grow][][][][][][]"));
            filterPanel.add(searchLbl);
            filterPanel.add(searchField, "growx");
            filterPanel.add(searchButton, "h 32!");
            filterPanel.add(statusLbl, "gapleft 8");
            filterPanel.add(statusFilter);
            filterPanel.add(roleLbl, "gapleft 6");
            filterPanel.add(roleFilter);
            filterPanel.add(actions, "gapleft 8");
        }
        filterPanel.revalidate();
        filterPanel.repaint();
    }

    private void styleModernTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(38);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ModernColors.BORDER_LIGHT);
        table.setBackground(Color.WHITE);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        table.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        table.getTableHeader().setBackground(ALT_ROW_BG);
        table.setFillsViewportHeight(true);

        DefaultTableCellRenderer stripedText = new StripedRenderer(SwingConstants.LEFT, false, false);
        DefaultTableCellRenderer stripedId = new StripedRenderer(SwingConstants.LEFT, true, true);
        DefaultTableCellRenderer stripedMoney = new StripedRenderer(SwingConstants.RIGHT, true, false);

        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(0).setCellRenderer(stripedId);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(1).setCellRenderer(new StripedBoldRenderer());
        table.getColumnModel().getColumn(2).setPreferredWidth(230);
        table.getColumnModel().getColumn(2).setCellRenderer(stripedText);
        table.getColumnModel().getColumn(3).setPreferredWidth(145);
        table.getColumnModel().getColumn(3).setCellRenderer(stripedMoney);
        table.getColumnModel().getColumn(4).setPreferredWidth(145);
        table.getColumnModel().getColumn(4).setCellRenderer(stripedMoney);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setCellRenderer(new Modul34BadgeRenderer());
        table.getColumnModel().getColumn(6).setPreferredWidth(115);
        table.getColumnModel().getColumn(6).setCellRenderer(new Modul34BadgeRenderer());
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 900;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildFilterBar(shouldCompact);
        }
    }

    public void setBidders(List<Bidder> bidders, long totalRecords, int page, int totalPages) {
        tableModel.setRows(bidders);
        totalLabel.setText(RupiahFormatter.formatPlain(totalRecords) + " Total Bidder");
        pageInfoLabel.setText("Halaman " + page + " / " + Math.max(1, totalPages));
        firstPageBtn.setEnabled(page > 1);
        prevPageBtn.setEnabled(page > 1);
        nextPageBtn.setEnabled(page < totalPages);
        lastPageBtn.setEnabled(page < totalPages);
        boolean empty = bidders == null || bidders.isEmpty();
        emptyStateLabel.setVisible(empty);
    }

    public void updateActiveSession(Bidder bidder) {
        if (bidder == null) {
            activeBidderNameLabel.setText("Belum Login (Tamu)");
            activeBidderEmailLabel.setText("Klik \"Login / Ganti Sesi\" untuk autentikasi JWT (:8081)");
            activeRoleBadge.updateBadge("• Role: Tamu", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
            saldoTersediaLabel.setText("Rp 0");
            saldoTertahanLabel.setText("Rp 0");
            return;
        }
        activeBidderNameLabel.setText(bidder.getNamaBidder() + " (#" + bidder.getIdBidder() + ")");
        activeBidderEmailLabel.setText(bidder.getEmail() != null ? bidder.getEmail() : "-");
        if (bidder.isOperatorOrAdmin()) {
            activeRoleBadge.updateBadge("• Role: " + bidder.getRole().toUpperCase(),
                    ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            activeRoleBadge.updateBadge("• Role: " + bidder.getRole(),
                    ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
        }
        saldoTersediaLabel.setText(RupiahFormatter.format(bidder.getSaldoTersedia()));
        saldoTertahanLabel.setText(RupiahFormatter.format(bidder.getSaldoTertahan()));
    }

    public void setOperatorControlsEnabled(boolean allowed) {
        this.operatorAllowed = allowed;
        applyMutationButtonState();
    }

    public void setMutationBusy(boolean busy) {
        this.mutationBusy = busy;
        applyMutationButtonState();
    }

    private void applyMutationButtonState() {
        boolean enabled = operatorAllowed && !mutationBusy;
        addButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        String tip = operatorAllowed
                ? (mutationBusy ? "Sedang memproses..." : null)
                : "Khusus role operator atau admin";
        addButton.setToolTipText(tip);
        editButton.setToolTipText(tip);
        deleteButton.setToolTipText(tip);
    }

    public void setWebSocketConnected(boolean connected, String statusText) {
        if (connected) {
            wsStatusBadge.updateBadge("• WS: LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            wsStatusBadge.updateBadge("• WS: Offline", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
        }
        wsStatusBadge.setToolTipText(statusText);
    }

    public void setEmptyMessage(String message) {
        emptyStateLabel.setText(message);
    }

    public Bidder getSelectedBidder() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        return tableModel.getRow(row);
    }

    // -------------------------------------------------------------------------
    // Modal Dialogs (Login & Create/Edit Bidder)
    // -------------------------------------------------------------------------

    public static class LoginCredentials {
        public final long bidderId;
        public final String email;
        public final String password;

        public LoginCredentials(long bidderId, String email, String password) {
            this.bidderId = bidderId;
            this.email = email;
            this.password = password;
        }
    }

    public LoginCredentials showLoginDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Login Sesi ALOSAURUS (Go Auth API)", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]", "[]8[]8[]14[]"));

        JTextField idField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JPasswordField passField = new JPasswordField(20);
        idField.putClientProperty("JTextField.placeholderText", "contoh: 500005");
        emailField.putClientProperty("JTextField.placeholderText", "user@example.com");
        idField.getAccessibleContext().setAccessibleName("Bidder ID");
        emailField.getAccessibleContext().setAccessibleName("Email");
        passField.getAccessibleContext().setAccessibleName("Password");

        JLabel info = new JLabel("Ketiga field (bidderId, email, password) wajib diisi sesuai kontrak POST /api/v1/auth/login.");
        info.setFont(info.getFont().deriveFont(Font.PLAIN, 11.5f));
        info.setForeground(ModernColors.TEXT_MUTED);
        dialog.add(info, "span 2, wrap, gapbottom 6");

        JLabel idLbl = new JLabel("Bidder ID *");
        idLbl.setLabelFor(idField);
        JLabel emailLbl = new JLabel("Email *");
        emailLbl.setLabelFor(emailField);
        JLabel passLbl = new JLabel("Password *");
        passLbl.setLabelFor(passField);

        dialog.add(idLbl);
        dialog.add(idField, "wrap");
        dialog.add(emailLbl);
        dialog.add(emailField, "wrap");
        dialog.add(passLbl);
        dialog.add(passField, "wrap");

        final LoginCredentials[] result = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton submitBtn = new JButton("Login");
        styleOutlineButton(cancelBtn);
        stylePrimaryButton(submitBtn);

        cancelBtn.addActionListener(e -> dialog.dispose());
        submitBtn.addActionListener(e -> {
            String rawId = idField.getText().trim();
            String email = emailField.getText().trim();
            char[] passChars = passField.getPassword();
            String password = new String(passChars);
            Arrays.fill(passChars, '\0');
            if (rawId.isEmpty() || email.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Bidder ID, email, dan password wajib diisi lengkap.",
                        "Validasi Login", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                long bidderId = Long.parseLong(rawId);
                if (bidderId <= 0 || bidderId > Integer.MAX_VALUE) {
                    throw new NumberFormatException();
                }
                result[0] = new LoginCredentials(bidderId, email, password);
                passField.setText("");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "Bidder ID harus berupa bilangan bulat antara 1 dan " + Integer.MAX_VALUE + ".",
                        "Validasi Login", JOptionPane.WARNING_MESSAGE);
            }
        });

        JPanel btnRow = new JPanel(new MigLayout("insets 0", "[]8[]"));
        btnRow.setOpaque(false);
        btnRow.add(cancelBtn, "h 34!");
        btnRow.add(submitBtn, "h 34!");
        dialog.add(btnRow, "span 2, right");

        dialog.getRootPane().setDefaultButton(submitBtn);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.pack();
        dialog.setMinimumSize(new Dimension(460, 230));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return result[0];
    }

    public static class BidderFormResult {
        public final Bidder bidder;
        public final String password;

        public BidderFormResult(Bidder bidder, String password) {
            this.bidder = bidder;
            this.password = password;
        }
    }

    public BidderFormResult showBidderFormDialog(Bidder existing) {
        boolean isEdit = existing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Data Bidder #" + existing.getIdBidder() : "Tambah Bidder Baru", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        JTextField namaField = new JTextField(isEdit ? existing.getNamaBidder() : "", 22);
        JTextField emailField = new JTextField(isEdit ? existing.getEmail() : "", 22);
        JPasswordField passField = new JPasswordField(22);
        JTextField saldoAvailField = new JTextField(isEdit ? String.valueOf(existing.getSaldoTersedia()) : "0", 16);
        JTextField saldoHoldField = new JTextField(isEdit ? String.valueOf(existing.getSaldoTertahan()) : "0", 16);
        JComboBox<String> statusCombo = new JComboBox<>(new String[] { "Aktif", "Nonaktif", "Dibekukan" });
        JComboBox<String> roleCombo = new JComboBox<>(new String[] { "bidder", "operator", "admin" });

        if (isEdit) {
            statusCombo.setSelectedItem(existing.getStatusAkun());
            roleCombo.setSelectedItem(existing.getRole());
        }

        JLabel namaLbl = new JLabel("Nama Bidder *");
        namaLbl.setLabelFor(namaField);
        JLabel emailFormLbl = new JLabel("Email *");
        emailFormLbl.setLabelFor(emailField);
        JLabel passFormLbl = new JLabel("Password *");
        passFormLbl.setLabelFor(passField);
        JLabel availLbl = new JLabel("Saldo Tersedia (Rp)");
        availLbl.setLabelFor(saldoAvailField);
        JLabel holdLbl = new JLabel("Saldo Tertahan (Rp)");
        holdLbl.setLabelFor(saldoHoldField);
        JLabel stLbl = new JLabel("Status Akun");
        stLbl.setLabelFor(statusCombo);
        JLabel rLbl = new JLabel("Role");
        rLbl.setLabelFor(roleCombo);

        dialog.add(namaLbl);
        dialog.add(namaField, "wrap");
        dialog.add(emailFormLbl);
        dialog.add(emailField, "wrap");
        if (!isEdit) {
            dialog.add(passFormLbl);
            dialog.add(passField, "wrap");
        }
        dialog.add(availLbl);
        dialog.add(saldoAvailField, "wrap");
        dialog.add(holdLbl);
        dialog.add(saldoHoldField, "wrap");
        dialog.add(stLbl);
        dialog.add(statusCombo, "wrap");
        dialog.add(rLbl);
        dialog.add(roleCombo, "wrap");

        final BidderFormResult[] out = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton saveBtn = new JButton(isEdit ? "Simpan Perubahan" : "Simpan Bidder");
        styleOutlineButton(cancelBtn);
        stylePrimaryButton(saveBtn);

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            String nama = namaField.getText().trim();
            String email = emailField.getText().trim();
            char[] passChars = passField.getPassword();
            String pass = new String(passChars);
            Arrays.fill(passChars, '\0');
            if (nama.isEmpty() || email.isEmpty() || (!isEdit && pass.isEmpty())) {
                JOptionPane.showMessageDialog(dialog,
                        "Nama, email" + (isEdit ? "" : ", dan password") + " wajib diisi.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                long avail = RupiahFormatter.parseStrict(saldoAvailField.getText());
                long hold = RupiahFormatter.parseStrict(saldoHoldField.getText());
                if (avail < 0 || hold < 0) {
                    JOptionPane.showMessageDialog(dialog,
                            "Saldo tidak boleh bernilai negatif.",
                            "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                Bidder target = isEdit
                        ? new Bidder(existing.getIdBidder(), nama, email, avail, hold,
                                (String) statusCombo.getSelectedItem(), (String) roleCombo.getSelectedItem())
                        : new Bidder(0, nama, email, avail, hold,
                                (String) statusCombo.getSelectedItem(), (String) roleCombo.getSelectedItem());
                out[0] = new BidderFormResult(target, pass);
                passField.setText("");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "Saldo harus berupa angka bulat IDR yang valid (tanpa desimal).",
                        "Validasi Nominal", JOptionPane.WARNING_MESSAGE);
            }
        });

        JPanel btnRow = new JPanel(new MigLayout("insets 0", "[]8[]"));
        btnRow.setOpaque(false);
        btnRow.add(cancelBtn, "h 34!");
        btnRow.add(saveBtn, "h 34!");
        dialog.add(btnRow, "span 2, right, gaptop 10");

        dialog.getRootPane().setDefaultButton(saveBtn);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(480, 340));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return out[0];
    }

    // -------------------------------------------------------------------------
    // Shared Styling Helpers (selaras Modul 1–2 tanpa mengubah view.ui.*)
    // -------------------------------------------------------------------------

    static void stylePrimaryButton(JButton btn) {
        btn.setBackground(ModernColors.PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12.5f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static void styleOutlineButton(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ModernColors.TEXT_DARK);
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static void styleDangerButton(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ModernColors.BADGE_RED_FG);
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static Color getBadgeBg(String value) {
        String norm = value != null ? value.trim().toLowerCase() : "";
        return switch (norm) {
            case "aktif", "selesai", "lunas", "diserahkan", "terverifikasi", "disetujui" ->
                ModernColors.BADGE_GREEN_BG;
            case "berlangsung", "live", "terjadwal", "operator", "admin" ->
                ModernColors.BADGE_TEAL_BG;
            case "menunggu", "pending", "menunggu pembayaran", "diproses", "proses" ->
                ModernColors.BADGE_AMBER_BG;
            case "dibatalkan", "batal", "nonaktif", "dibekukan", "gagal", "ditolak", "expired" ->
                ModernColors.BADGE_RED_BG;
            case "bidder" ->
                ModernColors.BADGE_BLUE_BG;
            default ->
                ModernColors.BADGE_SLATE_BG;
        };
    }

    static Color getBadgeFg(String value) {
        String norm = value != null ? value.trim().toLowerCase() : "";
        return switch (norm) {
            case "aktif", "selesai", "lunas", "diserahkan", "terverifikasi", "disetujui" ->
                ModernColors.BADGE_GREEN_FG;
            case "berlangsung", "live", "terjadwal", "operator", "admin" ->
                ModernColors.BADGE_TEAL_FG;
            case "menunggu", "pending", "menunggu pembayaran", "diproses", "proses" ->
                ModernColors.BADGE_AMBER_FG;
            case "dibatalkan", "batal", "nonaktif", "dibekukan", "gagal", "ditolak", "expired" ->
                ModernColors.BADGE_RED_FG;
            case "bidder" ->
                ModernColors.BADGE_BLUE_FG;
            default ->
                ModernColors.BADGE_SLATE_FG;
        };
    }

    static StatusBadge createBadge(String value) {
        if (value == null || value.isBlank()) {
            return new StatusBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
        }
        return new StatusBadge(value, getBadgeBg(value), getBadgeFg(value));
    }

    static final class Modul34BadgeRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            wrapper.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            wrapper.add(createBadge(value != null ? value.toString() : "-"));
            return wrapper;
        }
    }

    static final class StripedRenderer extends DefaultTableCellRenderer {
        private final boolean mono;
        private final boolean accentPrimary;

        StripedRenderer(int align, boolean mono, boolean accentPrimary) {
            this.mono = mono;
            this.accentPrimary = accentPrimary;
            setHorizontalAlignment(align);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            lbl.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (mono) {
                lbl.setFont(new Font(Font.MONOSPACED, accentPrimary ? Font.BOLD : Font.PLAIN, 12));
            }
            if (!isSelected) {
                lbl.setForeground(accentPrimary ? ModernColors.PRIMARY : ModernColors.TEXT_DARK);
            }
            return lbl;
        }
    }

    static final class StripedBoldRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            lbl.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12.5f));
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                lbl.setForeground(ModernColors.TEXT_DARK);
            }
            return lbl;
        }
    }

    private static final class BidderTableModel extends AbstractTableModel {
        private static final String[] COLS = {
                "ID", "NAMA BIDDER", "EMAIL", "SALDO TERSEDIA", "SALDO TERTAHAN", "ROLE", "STATUS"
        };
        private List<Bidder> rows = new ArrayList<>();

        void setRows(List<Bidder> newRows) {
            this.rows = newRows != null ? new ArrayList<>(newRows) : new ArrayList<>();
            fireTableDataChanged();
        }

        Bidder getRow(int idx) {
            return (idx >= 0 && idx < rows.size()) ? rows.get(idx) : null;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Bidder b = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> "#" + b.getIdBidder();
                case 1 -> b.getNamaBidder();
                case 2 -> b.getEmail();
                case 3 -> RupiahFormatter.format(b.getSaldoTersedia());
                case 4 -> RupiahFormatter.format(b.getSaldoTertahan());
                case 5 -> b.getRole();
                case 6 -> b.getStatusAkun();
                default -> "";
            };
        }
    }

    // -------------------------------------------------------------------------
    // Getters for BidderSesiController
    // -------------------------------------------------------------------------

    public JButton getLoginButton() { return loginButton; }
    public JButton getAddButton() { return addButton; }
    public JButton getRefreshMeButton() { return refreshMeButton; }
    public JTextField getSearchField() { return searchField; }
    public JComboBox<String> getStatusFilter() { return statusFilter; }
    public JComboBox<String> getRoleFilter() { return roleFilter; }
    public JButton getSearchButton() { return searchButton; }
    public JButton getResetFilterButton() { return resetFilterButton; }
    public JButton getRefreshButton() { return refreshButton; }
    public JButton getEditButton() { return editButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JTable getTable() { return table; }
    public JProgressBar getProgressBar() { return progressBar; }
    public JButton getFirstPageBtn() { return firstPageBtn; }
    public JButton getPrevPageBtn() { return prevPageBtn; }
    public JButton getNextPageBtn() { return nextPageBtn; }
    public JButton getLastPageBtn() { return lastPageBtn; }
    public JComboBox<Integer> getPageSizeCombo() { return pageSizeCombo; }
}
