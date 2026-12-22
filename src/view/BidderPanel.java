package view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;

import config.Modul34Config;
import model.Bidder;
import net.miginfocom.swing.MigLayout;
import util.RupiahFormatter;
import view.Modul34UiStyle.BadgeRenderer;
import view.Modul34UiStyle.StripedBoldRenderer;
import view.Modul34UiStyle.StripedRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

/**
 * Standalone JPanel Modul 3: Manajemen Bidder (500k rows paginated + sesi login & wallet aktif).
 * Styling bersama didelegasikan ke {@link Modul34UiStyle} dan dialog ke {@link Modul34Dialogs}.
 */
public class BidderPanel extends JPanel {
    private static final long serialVersionUID = 1L;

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

    public static class BidderFormResult {
        public final Bidder bidder;
        public final String password;

        public BidderFormResult(Bidder bidder, String password) {
            this.bidder = bidder;
            this.password = password;
        }
    }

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

        // Header Row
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

        Modul34UiStyle.styleOutlineButton(loginButton);
        Modul34UiStyle.stylePrimaryButton(addButton);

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
        Modul34UiStyle.styleOutlineButton(refreshMeButton);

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

        searchField.getAccessibleContext().setAccessibleName("Cari nama, email, atau ID bidder");
        searchField.putClientProperty("JTextField.placeholderText", "Cari nama, email, atau ID...");
        statusFilter.getAccessibleContext().setAccessibleName("Filter status akun bidder");
        roleFilter.getAccessibleContext().setAccessibleName("Filter role bidder");
        table.getAccessibleContext().setAccessibleName("Tabel daftar bidder");
        setOperatorControlsEnabled(false);
    }

    private JPanel buildWalletMiniStat(String caption, JLabel valueLabel) {
        JPanel box = new JPanel(new MigLayout("insets 4 10 4 10, wrap 1", "[right]"));
        box.setBackground(Modul34UiStyle.ALT_ROW_BG);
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
        Modul34UiStyle.stylePrimaryButton(searchButton);
        Modul34UiStyle.styleOutlineButton(resetFilterButton);
        Modul34UiStyle.styleOutlineButton(refreshButton);
        Modul34UiStyle.styleOutlineButton(editButton);
        Modul34UiStyle.styleDangerButton(deleteButton);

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
        Modul34UiStyle.styleBaseTable(table, 38);
        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(0).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, true, true));
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(1).setCellRenderer(new StripedBoldRenderer());
        table.getColumnModel().getColumn(2).setPreferredWidth(230);
        table.getColumnModel().getColumn(2).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, false, false));
        table.getColumnModel().getColumn(3).setPreferredWidth(145);
        table.getColumnModel().getColumn(3).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        table.getColumnModel().getColumn(4).setPreferredWidth(145);
        table.getColumnModel().getColumn(4).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setCellRenderer(new BadgeRenderer());
        table.getColumnModel().getColumn(6).setPreferredWidth(115);
        table.getColumnModel().getColumn(6).setCellRenderer(new BadgeRenderer());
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
        emptyStateLabel.setVisible(bidders == null || bidders.isEmpty());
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
        return row >= 0 ? tableModel.getRow(row) : null;
    }

    public LoginCredentials showLoginDialog() {
        return Modul34Dialogs.showLoginDialog(this);
    }

    public BidderFormResult showBidderFormDialog(Bidder existing) {
        return Modul34Dialogs.showBidderFormDialog(this, existing);
    }

    private static final class BidderTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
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
