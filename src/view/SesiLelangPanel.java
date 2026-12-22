package view;

import java.awt.Color;
import java.awt.Font;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;

import config.Modul34Config;
import model.SesiDetail;
import model.SesiLelang;
import net.miginfocom.swing.MigLayout;
import util.GsonFactory;
import util.RupiahFormatter;
import view.Modul34UiStyle.BadgeRenderer;
import view.Modul34UiStyle.StripedBoldRenderer;
import view.Modul34UiStyle.StripedRenderer;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;

/**
 * Standalone JPanel Modul 3: CRUD & Pengaturan Sesi Lelang (50k rows paginated + live countdown & WS sync).
 * Styling bersama didelegasikan ke {@link Modul34UiStyle} dan dialog ke {@link Modul34Dialogs}.
 */
public class SesiLelangPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final StatusBadge wsBadge = new StatusBadge("• WS: Offline",
            ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
    private final JButton loadLiveButton = new JButton("Muat Sesi Aktif");
    private final JButton addButton = new JButton("+ Buat Sesi");

    // Filter toolbar
    private final RoundedPanel filterPanel = new RoundedPanel(ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[] { "ALL", "Terjadwal", "Berlangsung", "Selesai", "Dibatalkan" });
    private final JButton searchButton = new JButton("Cari");
    private final JButton resetFilterButton = new JButton("Reset");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Hapus");

    // Main split grid (responsive)
    private final JPanel gridContainer = new JPanel();
    private final RoundedPanel leftCard = new RoundedPanel(
            new MigLayout("fill, insets 14", "[grow]", "[]8[grow]4[]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private final RoundedPanel rightCard = new RoundedPanel(
            new MigLayout("fillx, insets 16, wrap 1", "[grow]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

    // Table
    private final SesiTableModel tableModel = new SesiTableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel emptyLabel = new JLabel(
            "Belum ada sesi lelang yang dimuat. Klik \"Muat Sesi Aktif\" atau \"Refresh\".",
            SwingConstants.CENTER);
    private final JProgressBar progressBar = new JProgressBar();

    // Pagination footer
    private final JLabel totalLabel = new JLabel("0 Total Sesi");
    private final JButton firstPageBtn = new JButton("<<");
    private final JButton prevPageBtn = new JButton("<");
    private final JLabel pageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JButton nextPageBtn = new JButton(">");
    private final JButton lastPageBtn = new JButton(">>");
    private final JComboBox<Integer> pageSizeCombo = new JComboBox<>(Modul34Config.PAGE_SIZE_OPTIONS);

    // Right card: Detail & Countdown Inspector
    private final JLabel detailTitleLabel = new JLabel("Pilih Sesi Lelang");
    private final JLabel detailSubLabel = new JLabel("Klik baris di tabel untuk memuat detail lengkap (GET /api/v1/auctions/{id}).");
    private final StatusBadge detailStatusBadge = new StatusBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
    private final JLabel detailSesiIdVal = new JLabel("-");
    private final JLabel detailLotIdVal = new JLabel("-");
    private final JLabel detailItemVal = new JLabel("-");
    private final JLabel detailHargaAwalVal = new JLabel("-");
    private final JLabel detailHargaKiniVal = new JLabel("-");
    private final JLabel detailKelipatanVal = new JLabel("-");
    private final JLabel detailPemenangVal = new JLabel("-");
    private final JLabel detailMulaiVal = new JLabel("-");
    private final JLabel detailSelesaiVal = new JLabel("-");
    private final JLabel detailExtendedVal = new JLabel("-");
    private final JLabel detailCountdownVal = new JLabel("--:--:--");
    private final JButton detailRefreshBtn = new JButton("Muat Detail");
    private final JButton detailSettleBtn = new JButton("Finalisasi / Settle Sesi");
    private final JLabel roleHintLabel = new JLabel("Role operator/admin diperlukan untuk finalisasi sesi.");

    private boolean compactMode = false;
    private boolean operatorAllowed = false;
    private boolean mutationBusy = false;

    public SesiLelangPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 24 28 18 28", "[grow]", "[]14[]12[grow]10[]"));

        // Header Row
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("3. Sesi Lelang & Countdown Live");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Atur jadwal sesi (50k rows), kelipatan bid, pantau harga realtime WS, dan finalisasi pemenang.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        Modul34UiStyle.styleOutlineButton(loadLiveButton);
        Modul34UiStyle.stylePrimaryButton(addButton);

        JPanel headerActions = new JPanel(new MigLayout("insets 0", "[]8[]8[]"));
        headerActions.setOpaque(false);
        headerActions.add(wsBadge);
        headerActions.add(loadLiveButton, "h 38!");
        headerActions.add(addButton, "h 38!");

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(headerActions, "right");
        add(headerRow, "growx, wrap");

        rebuildFilterBar(false);
        add(filterPanel, "growx, wrap");

        // Left card: table
        JPanel tableHeader = new JPanel(new MigLayout("fillx, insets 0 2 2 2", "[grow][]"));
        tableHeader.setOpaque(false);
        JLabel tblTitle = new JLabel("Daftar Sesi Lelang");
        tblTitle.setFont(tblTitle.getFont().deriveFont(Font.BOLD, 14.5f));
        tblTitle.setForeground(ModernColors.TEXT_DARK);
        progressBar.setStringPainted(true);
        progressBar.setString("Siap");
        tableHeader.add(tblTitle, "left");
        tableHeader.add(progressBar, "right, h 18!, w 210!");
        leftCard.add(tableHeader, "growx, wrap");

        styleModernTable();
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        leftCard.add(sp, "grow, wrap");

        emptyLabel.setForeground(ModernColors.TEXT_MUTED);
        emptyLabel.setFont(emptyLabel.getFont().deriveFont(Font.PLAIN, 12f));
        emptyLabel.setVisible(false);
        leftCard.add(emptyLabel, "growx");

        buildDetailCard();
        gridContainer.setOpaque(false);
        rebuildGrid(false);
        add(gridContainer, "grow, wrap");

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

        searchField.putClientProperty("JTextField.placeholderText", "Cari ID sesi, lot, atau item...");
        searchField.getAccessibleContext().setAccessibleName("Cari sesi lelang");
        statusFilter.getAccessibleContext().setAccessibleName("Filter status sesi lelang");
        table.getAccessibleContext().setAccessibleName("Tabel daftar sesi lelang");
        setOperatorControlsEnabled(false);
    }

    private void buildDetailCard() {
        JPanel top = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        top.setOpaque(false);
        detailTitleLabel.setFont(detailTitleLabel.getFont().deriveFont(Font.BOLD, 15f));
        detailTitleLabel.setForeground(ModernColors.TEXT_DARK);
        top.add(detailTitleLabel, "left");
        top.add(detailStatusBadge, "right");
        rightCard.add(top, "growx");

        detailSubLabel.setFont(detailSubLabel.getFont().deriveFont(Font.PLAIN, 11.5f));
        detailSubLabel.setForeground(ModernColors.TEXT_MUTED);
        rightCard.add(detailSubLabel, "gaptop 2, growx");

        RoundedPanel countdownBox = new RoundedPanel(
                new MigLayout("fillx, insets 10 14 10 14", "[grow][]"),
                Modul34UiStyle.ALT_ROW_BG, ModernColors.BORDER_LIGHT, 10);
        JLabel cdCap = new JLabel("SISA WAKTU SESI");
        cdCap.setFont(cdCap.getFont().deriveFont(Font.BOLD, 10.5f));
        cdCap.setForeground(ModernColors.TEXT_MUTED);
        detailCountdownVal.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        detailCountdownVal.setForeground(ModernColors.PRIMARY);
        countdownBox.add(cdCap, "left");
        countdownBox.add(detailCountdownVal, "right");
        rightCard.add(countdownBox, "gaptop 10, growx");

        JPanel kv = new JPanel(new MigLayout("fillx, insets 4 0 4 0, wrap 2",
                "[left][right, grow]", "[]6[]6[]6[]6[]6[]6[]6[]6[]6[]"));
        kv.setOpaque(false);
        Modul34UiStyle.addKvRow(kv, "Sesi ID (retained)", detailSesiIdVal, false, true);
        Modul34UiStyle.addKvRow(kv, "Kurasi Lot ID", detailLotIdVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Nama Item", detailItemVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Harga Awal", detailHargaAwalVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Harga Saat Ini", detailHargaKiniVal, false, true);
        Modul34UiStyle.addKvRow(kv, "Kelipatan Bid", detailKelipatanVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Pemenang Sementara", detailPemenangVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Waktu Mulai", detailMulaiVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Waktu Selesai", detailSelesaiVal, false, false);
        Modul34UiStyle.addKvRow(kv, "Extended Until", detailExtendedVal, false, false);
        rightCard.add(kv, "gaptop 8, growx");

        rightCard.add(new JSeparator(), "gaptop 6, gapbottom 6, growx");

        Modul34UiStyle.styleOutlineButton(detailRefreshBtn);
        Modul34UiStyle.stylePrimaryButton(detailSettleBtn);
        detailSettleBtn.setEnabled(false);

        JPanel btnRow = new JPanel(new MigLayout("fillx, insets 0", "[][grow]"));
        btnRow.setOpaque(false);
        btnRow.add(detailRefreshBtn, "h 34!");
        btnRow.add(detailSettleBtn, "growx, h 34!");
        rightCard.add(btnRow, "growx");

        roleHintLabel.setFont(roleHintLabel.getFont().deriveFont(Font.PLAIN, 11f));
        roleHintLabel.setForeground(ModernColors.TEXT_MUTED);
        rightCard.add(roleHintLabel, "gaptop 4, growx");
    }

    private void rebuildFilterBar(boolean compact) {
        filterPanel.removeAll();
        Modul34UiStyle.stylePrimaryButton(searchButton);
        Modul34UiStyle.styleOutlineButton(resetFilterButton);
        Modul34UiStyle.styleOutlineButton(refreshButton);
        Modul34UiStyle.styleOutlineButton(editButton);
        Modul34UiStyle.styleDangerButton(deleteButton);

        JPanel actions = new JPanel(new MigLayout("insets 0", "[]6[]6[]6[]"));
        actions.setOpaque(false);
        actions.add(resetFilterButton, "h 32!");
        actions.add(refreshButton, "h 32!");
        actions.add(editButton, "h 32!");
        actions.add(deleteButton, "h 32!");

        JLabel searchLbl = new JLabel(compact ? "Cari:" : "Cari Sesi/Lot:");
        searchLbl.setLabelFor(searchField);
        JLabel statusLbl = new JLabel("Status:");
        statusLbl.setLabelFor(statusFilter);

        if (compact) {
            filterPanel.setLayout(new MigLayout("fillx, wrap 2, insets 10 14 10 14", "[][grow]"));
            filterPanel.add(searchLbl);
            JPanel sRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
            sRow.setOpaque(false);
            sRow.add(searchField, "growx");
            sRow.add(searchButton, "h 32!");
            filterPanel.add(sRow, "growx");
            filterPanel.add(statusLbl);
            filterPanel.add(statusFilter, "growx");
            filterPanel.add(actions, "span 2, right");
        } else {
            filterPanel.setLayout(new MigLayout("fillx, insets 10 14 10 14", "[][grow][][][][]"));
            filterPanel.add(searchLbl);
            filterPanel.add(searchField, "growx");
            filterPanel.add(searchButton, "h 32!");
            filterPanel.add(statusLbl, "gapleft 8");
            filterPanel.add(statusFilter);
            filterPanel.add(actions, "gapleft 8");
        }
        filterPanel.revalidate();
        filterPanel.repaint();
    }

    private void rebuildGrid(boolean compact) {
        gridContainer.removeAll();
        if (compact) {
            gridContainer.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[grow][]"));
            gridContainer.add(leftCard, "grow");
            gridContainer.add(rightCard, "growx");
        } else {
            gridContainer.setLayout(new MigLayout("fill, insets 0", "[65%, grow]16[35%, grow]", "[grow]"));
            gridContainer.add(leftCard, "grow");
            gridContainer.add(rightCard, "growx, top");
        }
        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private void styleModernTable() {
        Modul34UiStyle.styleBaseTable(table, 38);
        table.getColumnModel().getColumn(0).setPreferredWidth(75);
        table.getColumnModel().getColumn(0).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, true, true));
        table.getColumnModel().getColumn(1).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, true, false));
        table.getColumnModel().getColumn(2).setPreferredWidth(115);
        table.getColumnModel().getColumn(2).setCellRenderer(new StripedRenderer(SwingConstants.CENTER, true, false));
        table.getColumnModel().getColumn(3).setPreferredWidth(125);
        table.getColumnModel().getColumn(3).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        table.getColumnModel().getColumn(4).setPreferredWidth(135);
        table.getColumnModel().getColumn(4).setCellRenderer(new StripedBoldRenderer());
        table.getColumnModel().getColumn(5).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setCellRenderer(new StripedRenderer(SwingConstants.CENTER, true, false));
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.getColumnModel().getColumn(6).setCellRenderer(new BadgeRenderer());
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 940;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildFilterBar(shouldCompact);
            rebuildGrid(shouldCompact);
        }
    }

    public void setSessions(List<SesiLelang> list, long totalRecords, int page, int totalPages) {
        tableModel.setRows(list);
        totalLabel.setText(RupiahFormatter.formatPlain(totalRecords) + " Total Sesi");
        pageInfoLabel.setText("Halaman " + page + " / " + Math.max(1, totalPages));
        firstPageBtn.setEnabled(page > 1);
        prevPageBtn.setEnabled(page > 1);
        nextPageBtn.setEnabled(page < totalPages);
        lastPageBtn.setEnabled(page < totalPages);
        emptyLabel.setVisible(list == null || list.isEmpty());
    }

    public void refreshCountdowns() {
        tableModel.fireCountdownsChanged();
    }

    public void showDetail(SesiDetail detail) {
        if (detail == null) {
            detailTitleLabel.setText("Pilih Sesi Lelang");
            detailSubLabel.setText("Klik baris di tabel untuk memuat detail lengkap (GET /api/v1/auctions/{id}).");
            detailStatusBadge.updateBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
            detailSesiIdVal.setText("-");
            detailLotIdVal.setText("-");
            detailItemVal.setText("-");
            detailHargaAwalVal.setText("-");
            detailHargaKiniVal.setText("-");
            detailKelipatanVal.setText("-");
            detailPemenangVal.setText("-");
            detailMulaiVal.setText("-");
            detailSelesaiVal.setText("-");
            detailExtendedVal.setText("-");
            detailCountdownVal.setText("--:--:--");
            return;
        }
        detailTitleLabel.setText("Detail Sesi #" + detail.getSesiId());
        String sub = detail.getNamaSeller() != null ? "Seller: " + detail.getNamaSeller() : "Lot #" + detail.getIdKurasiLot();
        if (detail.getJumlahBid() > 0) sub += " • " + detail.getJumlahBid() + " bid";
        detailSubLabel.setText(sub);

        String st = detail.getStatusSesi();
        detailStatusBadge.updateBadge(st, Modul34UiStyle.getBadgeBg(st), Modul34UiStyle.getBadgeFg(st));

        detailSesiIdVal.setText("#" + detail.getSesiId());
        detailLotIdVal.setText("#" + detail.getIdKurasiLot());
        detailItemVal.setText(detail.getNamaItem() != null ? detail.getNamaItem() : "-");
        detailHargaAwalVal.setText(detail.getHargaAwal() > 0 ? RupiahFormatter.format(detail.getHargaAwal()) : "-");
        detailHargaKiniVal.setText(RupiahFormatter.format(detail.getHargaSaatIni()));
        detailKelipatanVal.setText(RupiahFormatter.format(detail.getKelipatanBid()));
        if (detail.getNamaPemenang() != null && !detail.getNamaPemenang().isBlank()) {
            detailPemenangVal.setText(detail.getNamaPemenang());
        } else if (detail.getIdPemenangSementara() != null) {
            detailPemenangVal.setText("Bidder #" + detail.getIdPemenangSementara());
        } else {
            detailPemenangVal.setText("Belum ada");
        }
        detailMulaiVal.setText(GsonFactory.formatDisplayWib(detail.getWaktuMulai()));
        detailSelesaiVal.setText(GsonFactory.formatDisplayWib(detail.getWaktuSelesai()));
        detailExtendedVal.setText(detail.getExtendedUntil() != null
                ? GsonFactory.formatDisplayWib(detail.getExtendedUntil())
                : "Tidak diperpanjang");
        updateDetailCountdown(detail);
    }

    public void updateDetailCountdown(SesiDetail detail) {
        if (detail == null) {
            detailCountdownVal.setText("--:--:--");
            return;
        }
        String st = detail.getStatusSesi();
        if ("Selesai".equalsIgnoreCase(st)) {
            detailCountdownVal.setText("SELESAI");
            detailCountdownVal.setForeground(ModernColors.BADGE_GREEN_FG);
            return;
        }
        if ("Dibatalkan".equalsIgnoreCase(st)) {
            detailCountdownVal.setText("DIBATALKAN");
            detailCountdownVal.setForeground(ModernColors.BADGE_RED_FG);
            return;
        }
        String cd = formatCountdown(detail.getEffectiveEndTime());
        detailCountdownVal.setText(cd);
        detailCountdownVal.setForeground("Berakhir".equals(cd) ? ModernColors.BADGE_RED_FG : ModernColors.PRIMARY);
    }

    public void setOperatorControlsEnabled(boolean isOperatorOrAdmin) {
        this.operatorAllowed = isOperatorOrAdmin;
        applyOperatorButtonState();
    }

    public void setMutationBusy(boolean busy) {
        this.mutationBusy = busy;
        applyOperatorButtonState();
    }

    private void applyOperatorButtonState() {
        boolean enabled = operatorAllowed && !mutationBusy;
        addButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        detailSettleBtn.setEnabled(enabled);

        if (operatorAllowed) {
            roleHintLabel.setText("Akses Operator/Admin aktif — dapat kelola & finalisasi sesi.");
            roleHintLabel.setForeground(ModernColors.BADGE_TEAL_FG);
            detailSettleBtn.setToolTipText(mutationBusy ? "Sedang memproses..." : "Finalisasi sesi ke transaksi_escrow (idempotent)");
            addButton.setToolTipText(null);
            editButton.setToolTipText(null);
            deleteButton.setToolTipText(null);
        } else {
            roleHintLabel.setText("Hanya role operator/admin yang dapat mengelola atau memfinalisasi sesi.");
            roleHintLabel.setForeground(ModernColors.TEXT_MUTED);
            String tip = "Login sebagai operator atau admin untuk mengaktifkan tombol ini";
            detailSettleBtn.setToolTipText(tip);
            addButton.setToolTipText(tip);
            editButton.setToolTipText(tip);
            deleteButton.setToolTipText(tip);
        }
    }

    public boolean hasActiveCountdownRows() {
        for (SesiLelang s : tableModel.getRows()) {
            String st = s.getStatusSesi();
            if (!"Selesai".equalsIgnoreCase(st) && !"Dibatalkan".equalsIgnoreCase(st)
                    && s.getEffectiveEndTime() != null) {
                return true;
            }
        }
        return false;
    }

    public void setWebSocketConnected(boolean connected, String statusText) {
        if (connected) {
            wsBadge.updateBadge("• WS: LIVE", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            wsBadge.updateBadge("• WS: Offline", ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
        }
        wsBadge.setToolTipText(statusText);
    }

    public SesiLelang getSelectedSesi() {
        int row = table.getSelectedRow();
        return row >= 0 ? tableModel.getRow(row) : null;
    }

    public List<SesiLelang> getCurrentRows() {
        return tableModel.getRows();
    }

    public void notifyRowUpdated(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < tableModel.getRowCount()) {
            tableModel.fireTableRowsUpdated(rowIndex, rowIndex);
        }
    }

    public SesiLelang showSesiFormDialog(SesiLelang existing) {
        return Modul34Dialogs.showSesiFormDialog(this, existing);
    }

    public static String formatCountdown(Instant endTime) {
        return Modul34UiStyle.formatCountdown(endTime);
    }

    private static final class SesiTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COLS = {
                "ID SESI", "LOT ID", "COUNTDOWN", "KELIPATAN", "HARGA SAAT INI", "PEMENANG", "STATUS"
        };
        private List<SesiLelang> rows = new ArrayList<>();

        void setRows(List<SesiLelang> list) {
            this.rows = list != null ? new ArrayList<>(list) : new ArrayList<>();
            fireTableDataChanged();
        }

        List<SesiLelang> getRows() { return rows; }

        SesiLelang getRow(int idx) {
            return (idx >= 0 && idx < rows.size()) ? rows.get(idx) : null;
        }

        void fireCountdownsChanged() {
            for (int r = 0; r < rows.size(); r++) {
                fireTableCellUpdated(r, 2);
            }
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SesiLelang s = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> "#" + s.getId();
                case 1 -> "#" + s.getIdKurasiLot();
                case 2 -> {
                    String st = s.getStatusSesi();
                    if ("Selesai".equalsIgnoreCase(st)) yield "Selesai";
                    if ("Dibatalkan".equalsIgnoreCase(st)) yield "Batal";
                    yield formatCountdown(s.getEffectiveEndTime());
                }
                case 3 -> RupiahFormatter.format(s.getKelipatanBid());
                case 4 -> RupiahFormatter.format(s.getHargaSaatIni());
                case 5 -> s.getIdPemenangSementara() != null ? "#" + s.getIdPemenangSementara() : "-";
                case 6 -> s.getStatusSesi();
                default -> "";
            };
        }
    }

    public JButton getLoadLiveButton() { return loadLiveButton; }
    public JButton getAddButton() { return addButton; }
    public JTextField getSearchField() { return searchField; }
    public JComboBox<String> getStatusFilter() { return statusFilter; }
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
    public JButton getDetailRefreshBtn() { return detailRefreshBtn; }
    public JButton getDetailSettleBtn() { return detailSettleBtn; }
}
