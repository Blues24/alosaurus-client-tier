package view;

import java.awt.CardLayout;
import java.awt.Color;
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
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;

import config.Modul34Config;
import model.JenisPajak;
import model.MetodePembayaran;
import model.TransaksiEscrow;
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
 * Standalone JPanel Modul 4: Pajak, Metode Pembayaran, Checkout/Settlement & Riwayat Escrow (500k rows).
 * Styling bersama didelegasikan ke {@link Modul34UiStyle} dan dialog ke {@link Modul34Dialogs}.
 */
public class TransaksiPajakPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    public static final String TAB_CHECKOUT = "CHECKOUT";
    public static final String TAB_ESCROW = "ESCROW";
    public static final String TAB_MASTER = "MASTER";

    // Header & Sub-tabs
    private final StatusBadge roleBadge = new StatusBadge("• Role: Tamu",
            ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
    private final JButton primaryHeaderBtn = new JButton("Refresh Semua");
    private final JButton tabCheckoutBtn = new JButton("Checkout & Settlement");
    private final JButton tabEscrowBtn = new JButton("Riwayat Escrow (500k)");
    private final JButton tabMasterBtn = new JButton("Pajak & Metode Bayar");
    private final JProgressBar progressBar = new JProgressBar();
    private final JPanel navRow = new JPanel();

    private final CardLayout subCards = new CardLayout();
    private final JPanel subContent = new JPanel(subCards);

    // Realtime settlement banner
    private final RoundedPanel settlementBanner = new RoundedPanel(
            new MigLayout("fillx, insets 8 14 8 14", "[grow][]"),
            ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG, 10);
    private final JLabel settlementBannerLabel = new JLabel("");
    private final JButton dismissBannerBtn = new JButton("Tutup");

    // --- Tab 1: Checkout & Settlement ---
    private final JPanel checkoutGrid = new JPanel();
    private final RoundedPanel calcCard = new RoundedPanel(
            new MigLayout("fillx, insets 18, wrap 1", "[grow]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private final RoundedPanel opsCard = new RoundedPanel(
            new MigLayout("fillx, insets 18, wrap 1", "[grow]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

    private final JTextField settleSesiIdField = new JTextField(14);
    private final JTextField hargaTerbentukField = new JTextField("1000000", 16);
    private final JTextField platformFeePctField = new JTextField("5", 8);
    private final JComboBox<JenisPajak> pajakCombo = new JComboBox<>();
    private final JComboBox<MetodePembayaran> metodeCombo = new JComboBox<>();
    private final JTextField catatanField = new JTextField(20);
    private final JButton calcPreviewBtn = new JButton("Hitung Preview");
    private final JButton settleBtn = new JButton("Finalisasi / Settle Sesi");
    private final JLabel settleRoleNotice = new JLabel("Role operator/admin diperlukan untuk finalisasi sesi & inspeksi escrow.");

    private final JLabel brHargaVal = new JLabel("Rp 0");
    private final JLabel brFeeAppVal = new JLabel("Rp 0");
    private final JLabel brDasarVal = new JLabel("harga_terbentuk");
    private final JLabel brObjekPajakVal = new JLabel("Rp 0");
    private final JLabel brPajakVal = new JLabel("Rp 0");
    private final JLabel brBiayaMetodeVal = new JLabel("Rp 0");
    private final JLabel brTotalBidderVal = new JLabel("Rp 0");
    private final JLabel brDanaSellerVal = new JLabel("Rp 0");

    private final JTextField lookupEscrowIdField = new JTextField(14);
    private final JButton lookupEscrowBtn = new JButton("Inspeksi Escrow");
    private final JLabel txKodeVal = new JLabel("-");
    private final JLabel txSesiVal = new JLabel("-");
    private final JLabel txBidderVal = new JLabel("-");
    private final JLabel txHargaVal = new JLabel("-");
    private final JLabel txFeeAppVal = new JLabel("-");
    private final JLabel txPajakVal = new JLabel("-");
    private final JLabel txTotalVal = new JLabel("-");
    private final JLabel txSellerVal = new JLabel("-");
    private final JLabel txWaktuVal = new JLabel("-");
    private final StatusBadge txStatusBadge = new StatusBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
    private final JLabel txCatatanVal = new JLabel("-");

    // --- Tab 2: Riwayat Escrow (500k) ---
    private final RoundedPanel escrowFilterBar = new RoundedPanel(ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 12);
    private final JTextField escrowSearchField = new JTextField(20);
    private final JComboBox<String> escrowStatusFilter = new JComboBox<>(
            new String[] { "ALL", "Pending", "Menunggu Pembayaran", "Diproses", "Diserahkan", "Selesai", "Gagal" });
    private final JButton escrowSearchBtn = new JButton("Cari");
    private final JButton escrowRefreshBtn = new JButton("Refresh");
    private final JButton escrowInspectRowBtn = new JButton("Lihat Detail");
    private final EscrowTableModel escrowTableModel = new EscrowTableModel();
    private final JTable escrowTable = new JTable(escrowTableModel);
    private final JLabel escrowEmptyLabel = new JLabel("Belum ada data transaksi escrow yang dimuat.", SwingConstants.CENTER);
    private final JLabel escrowTotalLabel = new JLabel("0 Transaksi");
    private final JButton escrowFirstBtn = new JButton("<<");
    private final JButton escrowPrevBtn = new JButton("<");
    private final JLabel escrowPageInfoLabel = new JLabel("Halaman 1 / 1");
    private final JButton escrowNextBtn = new JButton(">");
    private final JButton escrowLastBtn = new JButton(">>");
    private final JComboBox<Integer> escrowPageSizeCombo = new JComboBox<>(Modul34Config.PAGE_SIZE_OPTIONS);

    // --- Tab 3: Master Pajak & Metode Pembayaran ---
    private final JPanel masterGrid = new JPanel();
    private final RoundedPanel pajakCard = new RoundedPanel(
            new MigLayout("fill, insets 14", "[grow]", "[]10[grow]8[]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private final RoundedPanel metodeCard = new RoundedPanel(
            new MigLayout("fill, insets 14", "[grow]", "[]10[grow]8[]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

    private final PajakTableModel pajakTableModel = new PajakTableModel();
    private final JTable pajakTable = new JTable(pajakTableModel);
    private final JButton addPajakBtn = new JButton("+ Tambah Pajak");
    private final JButton editPajakBtn = new JButton("Edit");
    private final JButton deletePajakBtn = new JButton("Hapus");
    private final JButton refreshPajakBtn = new JButton("Refresh");

    private final MetodeTableModel metodeTableModel = new MetodeTableModel();
    private final JTable metodeTable = new JTable(metodeTableModel);
    private final JButton addMetodeBtn = new JButton("+ Tambah Metode");
    private final JButton editMetodeBtn = new JButton("Edit");
    private final JButton deleteMetodeBtn = new JButton("Hapus");
    private final JButton refreshMetodeBtn = new JButton("Refresh");

    private String activeTab = TAB_CHECKOUT;
    private boolean compactMode = false;
    private boolean operatorAllowed = false;
    private boolean mutationBusy = false;

    public TransaksiPajakPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 24 28 18 28", "[grow]", "[]10[]8[]12[grow]"));

        // Header Row
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("4. Pajak, Pembayaran & Escrow");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Kalkulasi biaya/pajak otomatis, finalisasi sesi idempotent, dan riwayat escrow (500k rows).");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        Modul34UiStyle.stylePrimaryButton(primaryHeaderBtn);
        JPanel headerActions = new JPanel(new MigLayout("insets 0", "[]10[]"));
        headerActions.setOpaque(false);
        headerActions.add(roleBadge);
        headerActions.add(primaryHeaderBtn, "h 38!");

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(headerActions, "right");
        add(headerRow, "growx, wrap");

        // Sub-tab pill bar + progress bar
        tabCheckoutBtn.addActionListener(e -> switchSubTab(TAB_CHECKOUT));
        tabEscrowBtn.addActionListener(e -> switchSubTab(TAB_ESCROW));
        tabMasterBtn.addActionListener(e -> switchSubTab(TAB_MASTER));
        progressBar.setStringPainted(true);
        progressBar.setString("Siap");
        navRow.setOpaque(false);
        rebuildNavRow(false);
        add(navRow, "growx, wrap");

        // Realtime settlement notification banner
        settlementBannerLabel.setFont(settlementBannerLabel.getFont().deriveFont(Font.BOLD, 12f));
        settlementBannerLabel.setForeground(ModernColors.BADGE_GREEN_FG);
        dismissBannerBtn.setFont(dismissBannerBtn.getFont().deriveFont(Font.PLAIN, 11f));
        dismissBannerBtn.addActionListener(e -> settlementBanner.setVisible(false));
        settlementBanner.add(settlementBannerLabel, "growx");
        settlementBanner.add(dismissBannerBtn, "h 24!");
        settlementBanner.setVisible(false);
        add(settlementBanner, "growx, hidemode 3, wrap");

        subContent.setOpaque(false);
        subContent.add(buildCheckoutTab(), TAB_CHECKOUT);
        subContent.add(buildEscrowTab(), TAB_ESCROW);
        subContent.add(buildMasterTab(), TAB_MASTER);
        add(subContent, "grow");

        switchSubTab(TAB_CHECKOUT);
        setOperatorControlsEnabled(false);
    }

    private void rebuildNavRow(boolean compact) {
        navRow.removeAll();
        if (compact) {
            navRow.setLayout(new MigLayout("fillx, wrap 3, insets 0, gap 6 6", "[grow, fill][grow, fill][grow, fill]"));
            navRow.add(tabCheckoutBtn, "h 32!");
            navRow.add(tabEscrowBtn, "h 32!");
            navRow.add(tabMasterBtn, "h 32!");
            navRow.add(progressBar, "span 3, growx, h 18!");
        } else {
            navRow.setLayout(new MigLayout("fillx, insets 0", "[]8[]8[][grow][]"));
            navRow.add(tabCheckoutBtn, "h 32!");
            navRow.add(tabEscrowBtn, "h 32!");
            navRow.add(tabMasterBtn, "h 32!");
            navRow.add(new JLabel(""), "growx");
            navRow.add(progressBar, "w 220!, h 18!");
        }
        navRow.revalidate();
        navRow.repaint();
    }

    private JPanel buildCheckoutTab() {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 0", "[grow]", "[grow]"));
        wrapper.setOpaque(false);

        JLabel cTitle = new JLabel("Kalkulator Biaya & Pajak Otomatis");
        cTitle.setFont(cTitle.getFont().deriveFont(Font.BOLD, 15f));
        cTitle.setForeground(ModernColors.TEXT_DARK);
        JLabel cSub = new JLabel("Pratinjau rumus ComputeFees backend menggunakan aritmetika long eksak.");
        cSub.setFont(cSub.getFont().deriveFont(Font.PLAIN, 11.5f));
        cSub.setForeground(ModernColors.TEXT_MUTED);
        calcCard.add(cTitle);
        calcCard.add(cSub, "gaptop 2, gapbottom 10");

        JPanel form = new JPanel(new MigLayout("fillx, insets 0, wrap 2", "[145!][grow, fill]", "[]8[]8[]8[]8[]8[]"));
        form.setOpaque(false);
        settleSesiIdField.putClientProperty("JTextField.placeholderText", "contoh: 101");
        catatanField.putClientProperty("JTextField.placeholderText", "Opsional: catatan settlement");
        Modul34UiStyle.addFormRow(form, "ID Sesi Lelang *", settleSesiIdField);
        Modul34UiStyle.addFormRow(form, "Harga Terbentuk (Rp) *", hargaTerbentukField);
        Modul34UiStyle.addFormRow(form, "Platform Fee (%)", platformFeePctField);
        Modul34UiStyle.addFormRow(form, "Jenis Pajak", pajakCombo);
        Modul34UiStyle.addFormRow(form, "Metode Pembayaran", metodeCombo);
        Modul34UiStyle.addFormRow(form, "Catatan Transaksi", catatanField);
        calcCard.add(form, "growx");

        RoundedPanel breakdown = new RoundedPanel(
                new MigLayout("fillx, insets 12 16 12 16, wrap 2", "[left][right, grow]", "[]5[]5[]5[]5[]5[]6[]5[]"),
                Modul34UiStyle.ALT_ROW_BG, ModernColors.BORDER_LIGHT, 10);
        Modul34UiStyle.addKvRow(breakdown, "Harga Terbentuk", brHargaVal, false, false);
        Modul34UiStyle.addKvRow(breakdown, "Biaya Aplikasi (Platform)", brFeeAppVal, false, false);
        Modul34UiStyle.addKvRow(breakdown, "Dasar Pengenaan Pajak", brDasarVal, false, false);
        Modul34UiStyle.addKvRow(breakdown, "Objek Pajak", brObjekPajakVal, false, false);
        Modul34UiStyle.addKvRow(breakdown, "Nominal Pajak", brPajakVal, false, false);
        Modul34UiStyle.addKvRow(breakdown, "Biaya Layanan Tetap", brBiayaMetodeVal, false, false);
        breakdown.add(new JSeparator(), "span 2, growx, gaptop 4, gapbottom 4");
        Modul34UiStyle.addKvRow(breakdown, "TOTAL BAYAR BIDDER", brTotalBidderVal, true, true);
        Modul34UiStyle.addKvRow(breakdown, "DANA BERSIH SELLER", brDanaSellerVal, true, false);
        calcCard.add(breakdown, "gaptop 12, growx");

        Modul34UiStyle.styleOutlineButton(calcPreviewBtn);
        Modul34UiStyle.stylePrimaryButton(settleBtn);
        JPanel calcBtns = new JPanel(new MigLayout("fillx, insets 0", "[][grow]"));
        calcBtns.setOpaque(false);
        calcBtns.add(calcPreviewBtn, "h 36!");
        calcBtns.add(settleBtn, "growx, h 36!");
        calcCard.add(calcBtns, "gaptop 12, growx");

        settleRoleNotice.setFont(settleRoleNotice.getFont().deriveFont(Font.PLAIN, 11f));
        settleRoleNotice.setForeground(ModernColors.TEXT_MUTED);
        calcCard.add(settleRoleNotice, "gaptop 4, growx");

        JLabel oTitle = new JLabel("Inspeksi & Hasil Settlement Escrow");
        oTitle.setFont(oTitle.getFont().deriveFont(Font.BOLD, 15f));
        oTitle.setForeground(ModernColors.TEXT_DARK);
        opsCard.add(oTitle);

        JPanel lookupRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        lookupRow.setOpaque(false);
        lookupEscrowIdField.putClientProperty("JTextField.placeholderText", "Masukkan ID Transaksi Escrow...");
        Modul34UiStyle.styleOutlineButton(lookupEscrowBtn);
        lookupRow.add(lookupEscrowIdField, "growx");
        lookupRow.add(lookupEscrowBtn, "h 34!");
        opsCard.add(lookupRow, "gaptop 10, growx");

        JPanel statusLine = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        statusLine.setOpaque(false);
        JLabel ringkasanLbl = new JLabel("Ringkasan Transaksi");
        ringkasanLbl.setFont(ringkasanLbl.getFont().deriveFont(Font.BOLD, 12.5f));
        ringkasanLbl.setForeground(ModernColors.TEXT_DARK);
        statusLine.add(ringkasanLbl, "left");
        statusLine.add(txStatusBadge, "right");
        opsCard.add(statusLine, "gaptop 14, growx");

        RoundedPanel txBox = new RoundedPanel(
                new MigLayout("fillx, insets 12 16 12 16, wrap 2", "[left][right, grow]", "[]6[]6[]6[]6[]6[]6[]6[]6[]6[]"),
                Modul34UiStyle.ALT_ROW_BG, ModernColors.BORDER_LIGHT, 10);
        Modul34UiStyle.addKvRow(txBox, "Kode Transaksi", txKodeVal, false, true);
        Modul34UiStyle.addKvRow(txBox, "ID Sesi Lelang", txSesiVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "ID Bidder", txBidderVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "Harga Terbentuk", txHargaVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "Biaya Aplikasi", txFeeAppVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "Nominal Pajak", txPajakVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "Total Bayar Bidder", txTotalVal, true, true);
        Modul34UiStyle.addKvRow(txBox, "Dana Bersih Seller", txSellerVal, true, false);
        Modul34UiStyle.addKvRow(txBox, "Waktu Transaksi", txWaktuVal, false, false);
        Modul34UiStyle.addKvRow(txBox, "Catatan", txCatatanVal, false, false);
        opsCard.add(txBox, "gaptop 6, growx");

        checkoutGrid.setOpaque(false);
        rebuildCheckoutGrid(false);
        wrapper.add(checkoutGrid, "grow");
        return wrapper;
    }

    private JPanel buildEscrowTab() {
        JPanel tab = new JPanel(new MigLayout("fill, insets 0", "[grow]", "[]12[grow]10[]"));
        tab.setOpaque(false);

        Modul34UiStyle.stylePrimaryButton(escrowSearchBtn);
        Modul34UiStyle.styleOutlineButton(escrowRefreshBtn);
        Modul34UiStyle.styleOutlineButton(escrowInspectRowBtn);
        escrowSearchField.putClientProperty("JTextField.placeholderText", "Cari kode transaksi, ID sesi, atau bidder...");
        escrowSearchField.getAccessibleContext().setAccessibleName("Cari transaksi escrow");
        escrowStatusFilter.getAccessibleContext().setAccessibleName("Filter status serah terima escrow");
        escrowTable.getAccessibleContext().setAccessibleName("Tabel riwayat transaksi escrow");
        rebuildEscrowFilterBar(false);
        tab.add(escrowFilterBar, "growx, wrap");

        RoundedPanel tableCard = new RoundedPanel(
                new MigLayout("fill, insets 12", "[grow]", "[grow]4[]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
        styleEscrowTable();
        JScrollPane sp = new JScrollPane(escrowTable);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, "grow, wrap");

        escrowEmptyLabel.setForeground(ModernColors.TEXT_MUTED);
        escrowEmptyLabel.setFont(escrowEmptyLabel.getFont().deriveFont(Font.PLAIN, 12f));
        escrowEmptyLabel.setVisible(false);
        tableCard.add(escrowEmptyLabel, "growx");
        tab.add(tableCard, "grow, wrap");

        escrowPageSizeCombo.setSelectedItem(Modul34Config.DEFAULT_PAGE_SIZE);
        escrowTotalLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        escrowTotalLabel.setForeground(ModernColors.TEXT_MUTED);
        escrowPageInfoLabel.setFont(escrowPageInfoLabel.getFont().deriveFont(Font.BOLD, 12f));
        escrowPageInfoLabel.setForeground(ModernColors.TEXT_DARK);

        RoundedPanel pagingBar = new RoundedPanel(
                new MigLayout("fillx, insets 8 14 8 14", "[grow][][][][][][][grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        pagingBar.add(escrowTotalLabel, "left");
        pagingBar.add(escrowFirstBtn);
        pagingBar.add(escrowPrevBtn);
        pagingBar.add(escrowPageInfoLabel, "gapx 8");
        pagingBar.add(escrowNextBtn);
        pagingBar.add(escrowLastBtn);
        pagingBar.add(new JLabel("Baris/hal:"), "gapleft 10");
        pagingBar.add(escrowPageSizeCombo, "right");
        tab.add(pagingBar, "growx");
        return tab;
    }

    private void rebuildEscrowFilterBar(boolean compact) {
        escrowFilterBar.removeAll();
        JLabel searchLbl = new JLabel("Cari Escrow:");
        searchLbl.setLabelFor(escrowSearchField);
        JLabel statusLbl = new JLabel("Serah Terima:");
        statusLbl.setLabelFor(escrowStatusFilter);

        JPanel acts = new JPanel(new MigLayout("insets 0", "[]6[]"));
        acts.setOpaque(false);
        acts.add(escrowRefreshBtn, "h 32!");
        acts.add(escrowInspectRowBtn, "h 32!");

        if (compact) {
            escrowFilterBar.setLayout(new MigLayout("fillx, wrap 2, insets 10 14 10 14", "[][grow]"));
            escrowFilterBar.add(searchLbl);
            JPanel sRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
            sRow.setOpaque(false);
            sRow.add(escrowSearchField, "growx");
            sRow.add(escrowSearchBtn, "h 32!");
            escrowFilterBar.add(sRow, "growx");
            escrowFilterBar.add(statusLbl);
            escrowFilterBar.add(escrowStatusFilter, "growx");
            escrowFilterBar.add(acts, "span 2, right");
        } else {
            escrowFilterBar.setLayout(new MigLayout("fillx, insets 10 14 10 14", "[][grow][][][][]"));
            escrowFilterBar.add(searchLbl);
            escrowFilterBar.add(escrowSearchField, "growx");
            escrowFilterBar.add(escrowSearchBtn, "h 32!");
            escrowFilterBar.add(statusLbl, "gapleft 8");
            escrowFilterBar.add(escrowStatusFilter);
            escrowFilterBar.add(acts, "gapleft 8");
        }
        escrowFilterBar.revalidate();
        escrowFilterBar.repaint();
    }

    private JPanel buildMasterTab() {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 0", "[grow]", "[grow]"));
        wrapper.setOpaque(false);

        populateMasterCard(pajakCard, "Master Jenis Pajak", addPajakBtn, pajakTable,
                refreshPajakBtn, editPajakBtn, deletePajakBtn, 0, 3, 5);
        populateMasterCard(metodeCard, "Master Metode Pembayaran", addMetodeBtn, metodeTable,
                refreshMetodeBtn, editMetodeBtn, deleteMetodeBtn, 0, 3, 4);
        pajakTable.getAccessibleContext().setAccessibleName("Tabel master jenis pajak");
        metodeTable.getAccessibleContext().setAccessibleName("Tabel master metode pembayaran");

        masterGrid.setOpaque(false);
        rebuildMasterGrid(false);
        wrapper.add(masterGrid, "grow");
        return wrapper;
    }

    private void populateMasterCard(RoundedPanel card, String titleText, JButton addBtn, JTable tbl,
                                    JButton refreshBtn, JButton editBtn, JButton deleteBtn,
                                    int idCol, int numericCol, int statusCol) {
        JPanel header = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        header.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        title.setForeground(ModernColors.TEXT_DARK);
        Modul34UiStyle.stylePrimaryButton(addBtn);
        header.add(title, "left");
        header.add(addBtn, "right, h 32!");
        card.add(header, "growx, wrap");

        styleMasterTable(tbl, idCol, numericCol, statusCol);
        JScrollPane sp = new JScrollPane(tbl);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        card.add(sp, "grow, wrap");

        Modul34UiStyle.styleOutlineButton(refreshBtn);
        Modul34UiStyle.styleOutlineButton(editBtn);
        Modul34UiStyle.styleDangerButton(deleteBtn);
        JPanel btns = new JPanel(new MigLayout("insets 0", "[]6[]6[]"));
        btns.setOpaque(false);
        btns.add(refreshBtn, "h 30!");
        btns.add(editBtn, "h 30!");
        btns.add(deleteBtn, "h 30!");
        card.add(btns, "right");
    }

    private void styleEscrowTable() {
        Modul34UiStyle.styleBaseTable(escrowTable, 38);
        escrowTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        escrowTable.getColumnModel().getColumn(0).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, true, true));
        escrowTable.getColumnModel().getColumn(1).setPreferredWidth(65);
        escrowTable.getColumnModel().getColumn(1).setCellRenderer(new StripedRenderer(SwingConstants.CENTER, true, false));
        escrowTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        escrowTable.getColumnModel().getColumn(2).setCellRenderer(new StripedRenderer(SwingConstants.CENTER, true, false));
        escrowTable.getColumnModel().getColumn(3).setPreferredWidth(115);
        escrowTable.getColumnModel().getColumn(3).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        escrowTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        escrowTable.getColumnModel().getColumn(4).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        escrowTable.getColumnModel().getColumn(5).setPreferredWidth(100);
        escrowTable.getColumnModel().getColumn(5).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        escrowTable.getColumnModel().getColumn(6).setPreferredWidth(120);
        escrowTable.getColumnModel().getColumn(6).setCellRenderer(new StripedBoldRenderer());
        escrowTable.getColumnModel().getColumn(7).setPreferredWidth(120);
        escrowTable.getColumnModel().getColumn(7).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
        escrowTable.getColumnModel().getColumn(8).setPreferredWidth(120);
        escrowTable.getColumnModel().getColumn(8).setCellRenderer(new BadgeRenderer());
    }

    private void styleMasterTable(JTable tbl, int idCol, int numericCol, int statusCol) {
        Modul34UiStyle.styleBaseTable(tbl, 38);
        int colCount = tbl.getColumnModel().getColumnCount();
        for (int c = 0; c < colCount; c++) {
            if (c == idCol) {
                tbl.getColumnModel().getColumn(c).setPreferredWidth(65);
                tbl.getColumnModel().getColumn(c).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, true, true));
            } else if (c == numericCol) {
                tbl.getColumnModel().getColumn(c).setCellRenderer(new StripedRenderer(SwingConstants.RIGHT, true, false));
            } else if (c == statusCol) {
                tbl.getColumnModel().getColumn(c).setCellRenderer(new BadgeRenderer());
            } else {
                tbl.getColumnModel().getColumn(c).setCellRenderer(new StripedRenderer(SwingConstants.LEFT, false, false));
            }
        }
    }

    public void switchSubTab(String tabKey) {
        this.activeTab = tabKey;
        subCards.show(subContent, tabKey);
        styleSubTab(tabCheckoutBtn, TAB_CHECKOUT.equals(tabKey));
        styleSubTab(tabEscrowBtn, TAB_ESCROW.equals(tabKey));
        styleSubTab(tabMasterBtn, TAB_MASTER.equals(tabKey));
        primaryHeaderBtn.setText(switch (tabKey) {
            case TAB_ESCROW -> "Refresh Escrow";
            case TAB_MASTER -> "Refresh Master";
            default -> "Hitung & Refresh";
        });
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
        boolean shouldCompact = containerWidth < 940;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildNavRow(shouldCompact);
            rebuildEscrowFilterBar(shouldCompact);
            rebuildCheckoutGrid(shouldCompact);
            rebuildMasterGrid(shouldCompact);
        }
    }

    private void rebuildCheckoutGrid(boolean compact) {
        checkoutGrid.removeAll();
        if (compact) {
            checkoutGrid.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[][]"));
            checkoutGrid.add(calcCard, "growx");
            checkoutGrid.add(opsCard, "growx");
        } else {
            checkoutGrid.setLayout(new MigLayout("fill, insets 0", "[52%, grow]16[48%, grow]", "[grow]"));
            checkoutGrid.add(calcCard, "growx, top");
            checkoutGrid.add(opsCard, "growx, top");
        }
        checkoutGrid.revalidate();
        checkoutGrid.repaint();
    }

    private void rebuildMasterGrid(boolean compact) {
        masterGrid.removeAll();
        if (compact) {
            masterGrid.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[grow][grow]"));
            masterGrid.add(pajakCard, "grow");
            masterGrid.add(metodeCard, "grow");
        } else {
            masterGrid.setLayout(new MigLayout("fill, insets 0", "[50%, grow]16[50%, grow]", "[grow]"));
            masterGrid.add(pajakCard, "grow");
            masterGrid.add(metodeCard, "grow");
        }
        masterGrid.revalidate();
        masterGrid.repaint();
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
        settleBtn.setEnabled(enabled);
        lookupEscrowBtn.setEnabled(enabled);
        escrowInspectRowBtn.setEnabled(enabled);
        addPajakBtn.setEnabled(enabled);
        editPajakBtn.setEnabled(enabled);
        deletePajakBtn.setEnabled(enabled);
        addMetodeBtn.setEnabled(enabled);
        editMetodeBtn.setEnabled(enabled);
        deleteMetodeBtn.setEnabled(enabled);

        if (operatorAllowed) {
            roleBadge.updateBadge("• Role: Operator/Admin", ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
            settleRoleNotice.setText("Akses Operator/Admin aktif — dapat memfinalisasi sesi, kelola master & inspeksi escrow.");
            settleRoleNotice.setForeground(ModernColors.BADGE_TEAL_FG);
            settleBtn.setToolTipText(mutationBusy ? "Sedang memproses..." : "Finalisasi sesi ke transaksi_escrow (idempotent)");
            lookupEscrowBtn.setToolTipText("Ambil detail satu record transaksi_escrow berdasarkan ID");
        } else {
            roleBadge.updateBadge("• Role: Terbatas (Non-Op)", ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
            settleRoleNotice.setText("Role operator/admin diperlukan untuk finalisasi sesi, CRUD master & inspeksi escrow.");
            settleRoleNotice.setForeground(ModernColors.TEXT_MUTED);
            String tip = "Khusus operator atau admin";
            settleBtn.setToolTipText(tip);
            lookupEscrowBtn.setToolTipText(tip);
            escrowInspectRowBtn.setToolTipText(tip);
            addPajakBtn.setToolTipText(tip);
            editPajakBtn.setToolTipText(tip);
            deletePajakBtn.setToolTipText(tip);
            addMetodeBtn.setToolTipText(tip);
            editMetodeBtn.setToolTipText(tip);
            deleteMetodeBtn.setToolTipText(tip);
        }
    }

    public void updateRoleBadgeText(String roleName, boolean isOperatorOrAdmin) {
        if (roleName == null || roleName.isBlank()) {
            roleBadge.updateBadge("• Role: Tamu", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
            return;
        }
        if (isOperatorOrAdmin) {
            roleBadge.updateBadge("• Role: " + roleName.toUpperCase(), ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
        } else {
            roleBadge.updateBadge("• Role: " + roleName, ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
        }
    }

    public void showFeePreview(long hargaTerbentuk, long biayaAplikasi, String dasarPengenaan,
                               long objekPajak, long nominalPajak, long biayaLayananTetap,
                               long totalBayarBidder, long danaBersihSeller) {
        brHargaVal.setText(RupiahFormatter.format(hargaTerbentuk));
        brFeeAppVal.setText(RupiahFormatter.format(biayaAplikasi));
        brDasarVal.setText(dasarPengenaan);
        brObjekPajakVal.setText(RupiahFormatter.format(objekPajak));
        brPajakVal.setText(RupiahFormatter.format(nominalPajak));
        brBiayaMetodeVal.setText(RupiahFormatter.format(biayaLayananTetap));
        brTotalBidderVal.setText(RupiahFormatter.format(totalBayarBidder));
        brDanaSellerVal.setText(RupiahFormatter.format(danaBersihSeller));
    }

    public void showEscrowDetail(TransaksiEscrow tx) {
        if (tx == null) {
            txKodeVal.setText("-");
            txSesiVal.setText("-");
            txBidderVal.setText("-");
            txHargaVal.setText("-");
            txFeeAppVal.setText("-");
            txPajakVal.setText("-");
            txTotalVal.setText("-");
            txSellerVal.setText("-");
            txWaktuVal.setText("-");
            txCatatanVal.setText("-");
            txStatusBadge.updateBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
            return;
        }
        txKodeVal.setText(tx.getKodeTransaksi() != null ? tx.getKodeTransaksi() : "TX #" + tx.getId());
        txSesiVal.setText("#" + tx.getIdSesiLelang());
        txBidderVal.setText("#" + tx.getIdBidder());
        txHargaVal.setText(RupiahFormatter.format(tx.getHargaTerbentuk()));
        txFeeAppVal.setText(RupiahFormatter.format(tx.getBiayaAplikasi()));
        txPajakVal.setText(RupiahFormatter.format(tx.getNominalPajak()));
        txTotalVal.setText(RupiahFormatter.format(tx.getTotalBayarBidder()));
        txSellerVal.setText(RupiahFormatter.format(tx.getDanaBersihSeller()));
        txWaktuVal.setText(GsonFactory.formatDisplayWib(tx.getWaktuTransaksi()));
        txCatatanVal.setText(tx.getCatatanTransaksi() != null && !tx.getCatatanTransaksi().isBlank()
                ? tx.getCatatanTransaksi() : "-");
        String st = tx.getStatusSerahTerima();
        txStatusBadge.updateBadge(st, Modul34UiStyle.getBadgeBg(st), Modul34UiStyle.getBadgeFg(st));
    }

    public void showSettlementBanner(String message) {
        settlementBannerLabel.setText(message);
        settlementBanner.setVisible(true);
    }

    public void setPajakList(List<JenisPajak> list) {
        pajakTableModel.setRows(list);
        Object prev = pajakCombo.getSelectedItem();
        pajakCombo.removeAllItems();
        if (list != null) {
            for (JenisPajak jp : list) {
                if ("Aktif".equalsIgnoreCase(jp.getStatus())) {
                    pajakCombo.addItem(jp);
                }
            }
        }
        restoreComboSelection(pajakCombo, prev instanceof JenisPajak jp ? jp.getId() : -1L, JenisPajak::getId);
    }

    public void setMetodeList(List<MetodePembayaran> list) {
        metodeTableModel.setRows(list);
        Object prev = metodeCombo.getSelectedItem();
        metodeCombo.removeAllItems();
        if (list != null) {
            for (MetodePembayaran mp : list) {
                if ("Aktif".equalsIgnoreCase(mp.getStatus())) {
                    metodeCombo.addItem(mp);
                }
            }
        }
        restoreComboSelection(metodeCombo, prev instanceof MetodePembayaran mp ? mp.getId() : -1L, MetodePembayaran::getId);
    }

    private <T> void restoreComboSelection(JComboBox<T> combo, long targetId, java.util.function.ToLongFunction<T> idFn) {
        if (targetId <= 0) return;
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (idFn.applyAsLong(combo.getItemAt(i)) == targetId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    public void setEscrowPage(List<TransaksiEscrow> rows, long total, int page, int totalPages) {
        escrowTableModel.setRows(rows);
        escrowTotalLabel.setText(RupiahFormatter.formatPlain(total) + " Transaksi");
        escrowPageInfoLabel.setText("Halaman " + page + " / " + Math.max(1, totalPages));
        escrowFirstBtn.setEnabled(page > 1);
        escrowPrevBtn.setEnabled(page > 1);
        escrowNextBtn.setEnabled(page < totalPages);
        escrowLastBtn.setEnabled(page < totalPages);
        escrowEmptyLabel.setVisible(rows == null || rows.isEmpty());
    }

    public JenisPajak getSelectedPajak() {
        int r = pajakTable.getSelectedRow();
        return r >= 0 ? pajakTableModel.getRow(r) : null;
    }

    public MetodePembayaran getSelectedMetode() {
        int r = metodeTable.getSelectedRow();
        return r >= 0 ? metodeTableModel.getRow(r) : null;
    }

    public TransaksiEscrow getSelectedEscrow() {
        int r = escrowTable.getSelectedRow();
        return r >= 0 ? escrowTableModel.getRow(r) : null;
    }

    public JenisPajak showPajakFormDialog(JenisPajak existing) {
        return Modul34Dialogs.showPajakFormDialog(this, existing);
    }

    public MetodePembayaran showMetodeFormDialog(MetodePembayaran existing) {
        return Modul34Dialogs.showMetodeFormDialog(this, existing);
    }

    private static final class EscrowTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COLS = {
                "KODE TRANSAKSI", "SESI", "BIDDER", "HARGA", "FEE APP", "PAJAK",
                "TOTAL BIDDER", "DANA SELLER", "STATUS"
        };
        private List<TransaksiEscrow> rows = new ArrayList<>();

        void setRows(List<TransaksiEscrow> list) {
            this.rows = list != null ? new ArrayList<>(list) : new ArrayList<>();
            fireTableDataChanged();
        }

        TransaksiEscrow getRow(int idx) {
            return (idx >= 0 && idx < rows.size()) ? rows.get(idx) : null;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            TransaksiEscrow tx = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> tx.getKodeTransaksi() != null ? tx.getKodeTransaksi() : "TX #" + tx.getId();
                case 1 -> "#" + tx.getIdSesiLelang();
                case 2 -> "#" + tx.getIdBidder();
                case 3 -> RupiahFormatter.format(tx.getHargaTerbentuk());
                case 4 -> RupiahFormatter.format(tx.getBiayaAplikasi());
                case 5 -> RupiahFormatter.format(tx.getNominalPajak());
                case 6 -> RupiahFormatter.format(tx.getTotalBayarBidder());
                case 7 -> RupiahFormatter.format(tx.getDanaBersihSeller());
                case 8 -> tx.getStatusSerahTerima();
                default -> "";
            };
        }
    }

    private static final class PajakTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COLS = { "ID", "KODE", "NAMA PAJAK", "TARIF (%)", "DASAR", "STATUS" };
        private List<JenisPajak> rows = new ArrayList<>();

        void setRows(List<JenisPajak> list) {
            this.rows = list != null ? new ArrayList<>(list) : new ArrayList<>();
            fireTableDataChanged();
        }

        JenisPajak getRow(int idx) {
            return (idx >= 0 && idx < rows.size()) ? rows.get(idx) : null;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            JenisPajak jp = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> "#" + jp.getId();
                case 1 -> jp.getKodePajak();
                case 2 -> jp.getNamaPajak();
                case 3 -> jp.getPersentaseTarif() + "%";
                case 4 -> jp.getDasarPengenaan();
                case 5 -> jp.getStatus();
                default -> "";
            };
        }
    }

    private static final class MetodeTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COLS = { "ID", "NAMA METODE", "KATEGORI", "BIAYA TETAP", "STATUS" };
        private List<MetodePembayaran> rows = new ArrayList<>();

        void setRows(List<MetodePembayaran> list) {
            this.rows = list != null ? new ArrayList<>(list) : new ArrayList<>();
            fireTableDataChanged();
        }

        MetodePembayaran getRow(int idx) {
            return (idx >= 0 && idx < rows.size()) ? rows.get(idx) : null;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            MetodePembayaran mp = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> "#" + mp.getId();
                case 1 -> mp.getNamaMetode();
                case 2 -> mp.getKategoriMetode();
                case 3 -> RupiahFormatter.format(mp.getBiayaLayananTetap());
                case 4 -> mp.getStatus();
                default -> "";
            };
        }
    }

    public String getActiveTab() { return activeTab; }
    public JButton getPrimaryHeaderBtn() { return primaryHeaderBtn; }
    public JProgressBar getProgressBar() { return progressBar; }

    public JTextField getSettleSesiIdField() { return settleSesiIdField; }
    public JTextField getHargaTerbentukField() { return hargaTerbentukField; }
    public JTextField getPlatformFeePctField() { return platformFeePctField; }
    public JComboBox<JenisPajak> getPajakCombo() { return pajakCombo; }
    public JComboBox<MetodePembayaran> getMetodeCombo() { return metodeCombo; }
    public JTextField getCatatanField() { return catatanField; }
    public JButton getCalcPreviewBtn() { return calcPreviewBtn; }
    public JButton getSettleBtn() { return settleBtn; }
    public JTextField getLookupEscrowIdField() { return lookupEscrowIdField; }
    public JButton getLookupEscrowBtn() { return lookupEscrowBtn; }

    public JTextField getEscrowSearchField() { return escrowSearchField; }
    public JComboBox<String> getEscrowStatusFilter() { return escrowStatusFilter; }
    public JButton getEscrowSearchBtn() { return escrowSearchBtn; }
    public JButton getEscrowRefreshBtn() { return escrowRefreshBtn; }
    public JButton getEscrowInspectRowBtn() { return escrowInspectRowBtn; }
    public JTable getEscrowTable() { return escrowTable; }
    public JButton getEscrowFirstBtn() { return escrowFirstBtn; }
    public JButton getEscrowPrevBtn() { return escrowPrevBtn; }
    public JButton getEscrowNextBtn() { return escrowNextBtn; }
    public JButton getEscrowLastBtn() { return escrowLastBtn; }
    public JComboBox<Integer> getEscrowPageSizeCombo() { return escrowPageSizeCombo; }

    public JButton getAddPajakBtn() { return addPajakBtn; }
    public JButton getEditPajakBtn() { return editPajakBtn; }
    public JButton getDeletePajakBtn() { return deletePajakBtn; }
    public JButton getRefreshPajakBtn() { return refreshPajakBtn; }
    public JButton getAddMetodeBtn() { return addMetodeBtn; }
    public JButton getEditMetodeBtn() { return editMetodeBtn; }
    public JButton getDeleteMetodeBtn() { return deleteMetodeBtn; }
    public JButton getRefreshMetodeBtn() { return refreshMetodeBtn; }
}
