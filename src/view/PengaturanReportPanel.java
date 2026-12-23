package view;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import api.Modul56ApiClient;
import config.Modul34Config;
import controller.PengaturanReportController;
import model.LogReport;
import model.PengaturanSistem;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;
import view.ui.StatusBadge;
import worker.ReportExportWorker;

public class PengaturanReportPanel extends JPanel {
    private static final String TAB_PENGATURAN = "PENGATURAN";
    private static final String TAB_REPORT = "REPORT";

    private final PengaturanReportController controller;

    private final DefaultTableModel modelPengaturan;
    private final DefaultTableModel modelLogReport;
    private final JTable tblPengaturan;
    private final JTable tblLogReport;

    private final JButton tabPengaturanBtn = new JButton("Pengaturan Sistem");
    private final JButton tabReportBtn = new JButton("Generate Report (4 CSV)");
    private final JButton btnRefresh = new JButton("Refresh Data");
    private final JButton btnSimpan = new JButton("Simpan Perubahan");
    private final JButton btnHapusLog = new JButton("Hapus Log");

    private final CardLayout subCards = new CardLayout();
    private final JPanel subContent = new JPanel(subCards);

    private final JPanel pengaturanGrid = new JPanel();
    private final RoundedPanel pengaturanTableCard = new RoundedPanel(
            new MigLayout("fill, insets 18", "[grow]", "[]12[grow]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);
    private final RoundedPanel pengaturanFormCard = new RoundedPanel(
            new MigLayout("fillx, insets 18, wrap 1", "[grow]", "[]12[]4[]10[]4[]10[]4[]14[]"),
            ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

    private final JPanel exportButtonsGrid = new JPanel();
    private final List<JButton> exportButtons = new ArrayList<>();

    private final JTextField txtKunciTerpilih = new JTextField();
    private final JTextField txtKeteranganTerpilih = new JTextField();
    private final JTextField txtNilaiBaru = new JTextField();
    private final JTextField txtDibuatOleh = new JTextField("Daffa", 14);
    private final JProgressBar exportProgress = new JProgressBar();

    private final JLabel lblCountPengaturan = new JLabel("0 Parameter");
    private final JLabel lblCountLog = new JLabel("0 Log");
    private final JLabel lblStatus = new JLabel("Siap. Klik \"Refresh Data\" untuk memuat dari API Go (" + Modul34Config.API_BASE_URL + ").");

    private List<PengaturanSistem> daftarPengaturan = new ArrayList<>();
    private boolean compactMode = false;

    public PengaturanReportPanel() {
        this(new Modul56ApiClient());
    }

    public PengaturanReportPanel(Modul56ApiClient apiClient) {
        this.controller = new PengaturanReportController(apiClient);

        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 16 24 12 24", "[grow]", "[]10[]10[grow]8[]"));

        // Header Row (matching Modul 1 & 2)
        JPanel titleCol = new JPanel(new MigLayout("insets 0, wrap 1", "[grow]"));
        titleCol.setOpaque(false);
        JLabel title = new JLabel("6. Pengaturan & Report");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setForeground(ModernColors.TEXT_DARK);
        JLabel subtitle = new JLabel("Kelola parameter konfigurasi sistem dan export 4 laporan CSV asinkron dengan SwingWorker.");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 13f));
        subtitle.setForeground(ModernColors.TEXT_MUTED);
        titleCol.add(title);
        titleCol.add(subtitle, "gaptop 2");

        styleOutlineButton(btnRefresh);
        btnRefresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRefresh.addActionListener(e -> loadData());

        JPanel headerRow = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        headerRow.setOpaque(false);
        headerRow.add(titleCol, "left");
        headerRow.add(btnRefresh, "right, h 36!");
        add(headerRow, "growx, wrap");

        // Sub-module pill switcher (matching CatalogSellerHubPanel)
        JPanel subTabBar = new JPanel(new MigLayout("insets 0", "[]8[]"));
        subTabBar.setOpaque(false);
        tabPengaturanBtn.addActionListener(e -> switchTab(TAB_PENGATURAN));
        tabReportBtn.addActionListener(e -> switchTab(TAB_REPORT));
        subTabBar.add(tabPengaturanBtn, "h 32!");
        subTabBar.add(tabReportBtn, "h 32!");
        add(subTabBar, "growx, wrap");

        // Models & Tables
        modelPengaturan = createReadOnlyModel("ID", "KUNCI", "NILAI", "KETERANGAN", "DIPERBARUI");
        modelLogReport = createReadOnlyModel("ID LOG", "JENIS LAPORAN", "FORMAT", "NAMA FILE", "DIBUAT OLEH", "WAKTU");
        tblPengaturan = new JTable(modelPengaturan);
        tblLogReport = new JTable(modelLogReport);

        subContent.setOpaque(false);
        subContent.add(buildPengaturanTab(), TAB_PENGATURAN);
        subContent.add(buildReportTab(), TAB_REPORT);
        add(subContent, "grow, push, wmin 0, hmin 0, wrap");

        // Footer Status Bar
        RoundedPanel statusBar = new RoundedPanel(new MigLayout("fillx, insets 8 14 8 14", "[grow][]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 10);
        lblStatus.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        lblStatus.setForeground(ModernColors.TEXT_MUTED);
        JLabel apiHint = new JLabel("API: " + api.ApiClient.BASE_URL + " | Folder: ./reports/");
        apiHint.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        apiHint.setForeground(ModernColors.TEXT_MUTED);
        statusBar.add(lblStatus, "left, growx");
        statusBar.add(apiHint, "right");
        add(statusBar, "growx");

        switchTab(TAB_PENGATURAN);
    }

    private JPanel buildPengaturanTab() {
        // Left Card: Parameter Table
        JPanel tableHead = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        tableHead.setOpaque(false);
        JLabel tblTitle = new JLabel("Daftar Parameter Sistem");
        tblTitle.setFont(tblTitle.getFont().deriveFont(Font.BOLD, 15f));
        tblTitle.setForeground(ModernColors.TEXT_DARK);
        lblCountPengaturan.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        lblCountPengaturan.setForeground(ModernColors.TEXT_MUTED);
        tableHead.add(tblTitle, "left");
        tableHead.add(lblCountPengaturan, "right");
        pengaturanTableCard.add(tableHead, "growx, wrap");

        styleModernTable(tblPengaturan, "CFG", -1);
        tblPengaturan.getColumnModel().getColumn(1).setPreferredWidth(180);
        tblPengaturan.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12.5f));
                return lbl;
            }
        });
        tblPengaturan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                syncSelectedPengaturanToForm();
            }
        });

        JScrollPane sp = new JScrollPane(tblPengaturan);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        pengaturanTableCard.add(sp, "grow");

        // Right Card: Form Edit Parameter Terpilih
        JLabel formTitle = new JLabel("Ubah Pengaturan Terpilih");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(ModernColors.TEXT_DARK);

        txtKunciTerpilih.setEditable(false);
        txtKunciTerpilih.setBackground(ModernColors.CANVAS_BG);
        txtKeteranganTerpilih.setEditable(false);
        txtKeteranganTerpilih.setBackground(ModernColors.CANVAS_BG);

        JLabel lblKunci = formLabel("Kunci Parameter", txtKunciTerpilih);
        JLabel lblKet = formLabel("Keterangan", txtKeteranganTerpilih);
        JLabel lblNilai = formLabel("Nilai Baru", txtNilaiBaru);
        txtNilaiBaru.putClientProperty("JTextField.placeholderText", "Pilih baris di tabel lalu ubah nilai...");

        stylePrimaryButton(btnSimpan);
        btnSimpan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSimpan.addActionListener(e -> simpanPengaturanTerpilih());

        pengaturanFormCard.add(formTitle);
        pengaturanFormCard.add(lblKunci);
        pengaturanFormCard.add(txtKunciTerpilih, "growx, h 34!");
        pengaturanFormCard.add(lblKet);
        pengaturanFormCard.add(txtKeteranganTerpilih, "growx, h 34!");
        pengaturanFormCard.add(lblNilai);
        pengaturanFormCard.add(txtNilaiBaru, "growx, h 36!");
        pengaturanFormCard.add(btnSimpan, "growx, h 38!");

        pengaturanGrid.setOpaque(false);
        rebuildPengaturanGrid(false);
        return pengaturanGrid;
    }

    private JPanel buildReportTab() {
        JPanel root = new JPanel(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[]14[grow]"));
        root.setOpaque(false);

        // Export Control Card
        RoundedPanel exportCard = new RoundedPanel(
                new MigLayout("fillx, insets 14, wrap 1", "[grow]", "[]10[]8[]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

        JPanel topRow = new JPanel(new MigLayout("fillx, insets 0", "[grow, 0::][pref!][pref!]"));
        topRow.setOpaque(false);
        JLabel expTitle = new JLabel("Export Laporan CSV (Non-Blocking)");
        expTitle.setFont(expTitle.getFont().deriveFont(Font.BOLD, 15f));
        expTitle.setForeground(ModernColors.TEXT_DARK);
        JLabel lblOleh = new JLabel("Dibuat oleh:");
        lblOleh.setForeground(ModernColors.TEXT_MUTED);
        lblOleh.setLabelFor(txtDibuatOleh);
        topRow.add(expTitle, "left");
        topRow.add(lblOleh, "gapright 6");
        topRow.add(txtDibuatOleh, "w 150!, h 32!");
        exportCard.add(topRow, "growx");

        exportButtonsGrid.setOpaque(false);
        rebuildExportGrid(false);
        exportCard.add(exportButtonsGrid, "growx");

        exportProgress.setStringPainted(true);
        exportProgress.setString("Siap mengexport");
        exportCard.add(exportProgress, "growx, h 18!");
        root.add(exportCard, "growx");

        // Log Report Table Card
        RoundedPanel logCard = new RoundedPanel(
                new MigLayout("fill, insets 14", "[grow]", "[]10[grow]"),
                ModernColors.CARD_BG, ModernColors.BORDER_LIGHT, 14);

        JPanel logHead = new JPanel(new MigLayout("fillx, insets 0", "[grow][][]"));
        logHead.setOpaque(false);
        JLabel logTitle = new JLabel("Riwayat Generate Laporan");
        logTitle.setFont(logTitle.getFont().deriveFont(Font.BOLD, 15f));
        logTitle.setForeground(ModernColors.TEXT_DARK);
        lblCountLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        lblCountLog.setForeground(ModernColors.TEXT_MUTED);
        styleOutlineButton(btnHapusLog);
        btnHapusLog.setForeground(ModernColors.BADGE_RED_FG);
        btnHapusLog.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHapusLog.addActionListener(e -> hapusLogTerpilih());
        logHead.add(logTitle, "left");
        logHead.add(lblCountLog, "right, gapright 10");
        logHead.add(btnHapusLog, "right, h 30!");
        logCard.add(logHead, "growx, wrap");

        styleModernTable(tblLogReport, "RPT", 2);
        tblLogReport.setPreferredScrollableViewportSize(new java.awt.Dimension(0, 160));
        JScrollPane sp = new JScrollPane(tblLogReport);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        logCard.add(sp, "grow, hmin 80, wmin 0");

        root.add(logCard, "grow");
        return root;
    }

    private void rebuildPengaturanGrid(boolean compact) {
        pengaturanGrid.removeAll();
        if (compact) {
            pengaturanGrid.setLayout(new MigLayout("fill, insets 0, wrap 1", "[grow]", "[grow][]"));
            pengaturanGrid.add(pengaturanTableCard, "grow");
            pengaturanGrid.add(pengaturanFormCard, "growx");
        } else {
            pengaturanGrid.setLayout(new MigLayout("fill, insets 0", "[64%, grow]16[36%, grow]", "[grow]"));
            pengaturanGrid.add(pengaturanTableCard, "grow");
            pengaturanGrid.add(pengaturanFormCard, "growx, top");
        }
        pengaturanGrid.revalidate();
        pengaturanGrid.repaint();
    }

    private void rebuildExportGrid(boolean compact) {
        exportButtonsGrid.removeAll();
        exportButtons.clear();
        if (compact) {
            exportButtonsGrid.setLayout(new MigLayout("fillx, insets 0, wrap 2", "[grow, fill, 0::]10[grow, fill, 0::]", "[]10[]"));
        } else {
            exportButtonsGrid.setLayout(new MigLayout("fillx, insets 0", "[grow, fill, 0::]10[grow, fill, 0::]10[grow, fill, 0::]10[grow, fill, 0::]"));
        }
        exportButtonsGrid.add(buildExportCard("1. Riwayat Bid", "Lelang tertinggi & histori bid", ReportExportWorker.LAPORAN_RIWAYAT_BID));
        exportButtonsGrid.add(buildExportCard("2. Flash Sale", "Penjualan & klaim flash sale", ReportExportWorker.LAPORAN_FLASH_SALE));
        exportButtonsGrid.add(buildExportCard("3. Mutasi Escrow", "Hold, release, dan top-up saldo", ReportExportWorker.LAPORAN_ESCROW));
        exportButtonsGrid.add(buildExportCard("4. Notifikasi Live", "Log aktivitas & event server", ReportExportWorker.LAPORAN_NOTIFIKASI));
        exportButtonsGrid.revalidate();
        exportButtonsGrid.repaint();
    }

    private JPanel buildExportCard(String titleText, String descText, String jenisLaporan) {
        RoundedPanel card = new RoundedPanel(new MigLayout("fillx, insets 12 14 12 14, wrap 1", "[grow]"),
                ModernColors.CANVAS_BG, ModernColors.BORDER_LIGHT, 10);

        JLabel t = new JLabel(titleText);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
        t.setForeground(ModernColors.TEXT_DARK);
        JLabel d = new JLabel(descText);
        d.setFont(d.getFont().deriveFont(Font.PLAIN, 11.5f));
        d.setForeground(ModernColors.TEXT_MUTED);

        JButton btn = new JButton("Export CSV");
        stylePrimaryButton(btn);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> export(jenisLaporan));
        exportButtons.add(btn);

        card.add(t);
        card.add(d, "gaptop 2");
        card.add(btn, "growx, h 32!, gaptop 10");
        return card;
    }

    private JLabel formLabel(String text, Component target) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12f));
        lbl.setForeground(ModernColors.TEXT_DARK);
        lbl.setLabelFor(target);
        return lbl;
    }

    private void styleModernTable(JTable tbl, String codePrefix, int badgeCol) {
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

        tbl.getColumnModel().getColumn(0).setPreferredWidth(88);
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

        if (badgeCol >= 0 && badgeCol < tbl.getColumnCount()) {
            tbl.getColumnModel().getColumn(badgeCol).setPreferredWidth(90);
            TableCellRenderer formatBadgeRenderer = (table, value, isSelected, hasFocus, row, column) -> {
                JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 7));
                wrapper.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
                String text = value != null ? value.toString() : "CSV";
                wrapper.add(new StatusBadge(text, ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG));
                return wrapper;
            };
            tbl.getColumnModel().getColumn(badgeCol).setCellRenderer(formatBadgeRenderer);
        }
    }

    private void switchTab(String tabKey) {
        subCards.show(subContent, tabKey);
        styleSubTab(tabPengaturanBtn, TAB_PENGATURAN.equals(tabKey));
        styleSubTab(tabReportBtn, TAB_REPORT.equals(tabKey));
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

    private void syncSelectedPengaturanToForm() {
        int row = tblPengaturan.getSelectedRow();
        if (row < 0 || row >= daftarPengaturan.size()) {
            txtKunciTerpilih.setText("");
            txtKeteranganTerpilih.setText("");
            txtNilaiBaru.setText("");
            return;
        }
        PengaturanSistem p = daftarPengaturan.get(row);
        txtKunciTerpilih.setText(p.getKunci() != null ? p.getKunci() : "");
        txtKeteranganTerpilih.setText(p.getKeterangan() != null ? p.getKeterangan() : "");
        txtNilaiBaru.setText(p.getNilai() != null ? p.getNilai() : "");
    }

    public void loadData() {
        btnRefresh.setEnabled(false);
        setStatus("Memuat data Modul 6 dari server...", false);
        AtomicInteger pending = new AtomicInteger(2);
        AtomicInteger errors = new AtomicInteger(0);

        Runnable checkDone = () -> {
            if (pending.decrementAndGet() == 0) {
                btnRefresh.setEnabled(true);
                lblCountPengaturan.setText(modelPengaturan.getRowCount() + " Parameter");
                lblCountLog.setText(modelLogReport.getRowCount() + " Log");
                if (errors.get() > 0) {
                    setStatus("Sebagian data gagal dimuat (" + errors.get() + "/2 endpoint). Pastikan alosaurus-go aktif.", true);
                } else {
                    setStatus("Data Modul 6 selesai dimuat (" + modelPengaturan.getRowCount()
                            + " pengaturan, " + modelLogReport.getRowCount() + " log report).", false);
                }
            }
        };

        controller.loadPengaturan(list -> {
            daftarPengaturan = list;
            modelPengaturan.setRowCount(0);
            for (PengaturanSistem p : list) {
                modelPengaturan.addRow(new Object[] {
                        p.getIdPengaturan(), p.getKunci(), p.getNilai(), p.getKeterangan(), p.getDiperbaruiPada()
                });
            }
            syncSelectedPengaturanToForm();
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });

        controller.loadLogReport(100, list -> {
            modelLogReport.setRowCount(0);
            for (LogReport l : list) {
                modelLogReport.addRow(new Object[] {
                        l.getIdLogReport(), l.getJenisLaporan(), l.getFormatFile(),
                        l.getNamaFile(), l.getDibuatOleh(), l.getWaktuGenerate()
                });
            }
            checkDone.run();
        }, err -> {
            errors.incrementAndGet();
            checkDone.run();
        });
    }

    private void simpanPengaturanTerpilih() {
        int row = tblPengaturan.getSelectedRow();
        if (row < 0 || row >= daftarPengaturan.size()) {
            showError("Pilih salah satu baris pengaturan terlebih dahulu.");
            return;
        }
        String nilaiBaru = txtNilaiBaru.getText().trim();
        if (nilaiBaru.isEmpty()) {
            showError("Nilai baru tidak boleh kosong.");
            return;
        }
        PengaturanSistem target = daftarPengaturan.get(row);
        target.setNilai(nilaiBaru);
        btnSimpan.setEnabled(false);
        setStatus("Menyimpan perubahan '" + target.getKunci() + "'...", false);
        controller.simpanPengaturan(target, saved -> {
            btnSimpan.setEnabled(true);
            String kunci = saved != null && saved.getKunci() != null ? saved.getKunci() : target.getKunci();
            setStatus("Pengaturan '" + kunci + "' berhasil disimpan.", false);
            loadData();
        }, err -> {
            btnSimpan.setEnabled(true);
            setStatus("Gagal menyimpan pengaturan: " + err.getMessage(), true);
            showError("Gagal menyimpan pengaturan: " + err.getMessage());
        });
    }

    private void hapusLogTerpilih() {
        int row = tblLogReport.getSelectedRow();
        if (row < 0) {
            showError("Pilih salah satu baris log report terlebih dahulu.");
            return;
        }
        int idLog = modelLogReport.getValueAt(row, 0) instanceof Number n ? n.intValue() : 0;
        String namaFile = String.valueOf(modelLogReport.getValueAt(row, 3));
        if (idLog <= 0) {
            showError("ID log report tidak valid.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Hapus log report RPT-" + String.format("%03d", idLog) + " (" + namaFile + ")?",
                "Konfirmasi Hapus Log",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        btnHapusLog.setEnabled(false);
        setStatus("Menghapus log report RPT-" + String.format("%03d", idLog) + "...", false);
        controller.hapusLogReport(idLog, () -> {
            btnHapusLog.setEnabled(true);
            setStatus("Log report RPT-" + String.format("%03d", idLog) + " berhasil dihapus.", false);
            loadData();
        }, err -> {
            btnHapusLog.setEnabled(true);
            setStatus("Gagal menghapus log report: " + err.getMessage(), true);
            showError("Gagal menghapus log report: " + err.getMessage());
        });
    }

    private void export(String jenisLaporan) {
        String oleh = txtDibuatOleh.getText().trim();
        if (oleh.isEmpty()) {
            oleh = "System";
        }
        setExportBusy(true, "Mengexport " + jenisLaporan + "...");
        exportProgress.setIndeterminate(false);
        exportProgress.setValue(5);
        setStatus("Mengexport laporan CSV: " + jenisLaporan + "...", false);
        controller.exportLaporan(jenisLaporan, oleh, pct -> {
            exportProgress.setIndeterminate(false);
            exportProgress.setValue(pct);
            exportProgress.setString("Mengexport " + jenisLaporan + " (" + pct + "%)");
        }, file -> {
            setExportBusy(false, "Selesai: " + file.getName());
            setStatus("Berhasil disimpan: " + file.getAbsolutePath(), false);
            JOptionPane.showMessageDialog(this, "Laporan tersimpan di:\n" + file.getAbsolutePath());
            loadData();
        }, err -> {
            setExportBusy(false, "Export gagal");
            setStatus("Gagal export laporan: " + err.getMessage(), true);
            showError("Gagal export laporan: " + err.getMessage());
        });
    }

    private void setExportBusy(boolean busy, String text) {
        exportProgress.setIndeterminate(busy);
        exportProgress.setValue(busy ? 0 : 100);
        exportProgress.setString(text);
        for (JButton btn : exportButtons) {
            btn.setEnabled(!busy);
        }
    }

    public void applyResponsiveLayout(int containerWidth) {
        boolean shouldCompact = containerWidth < 960;
        if (shouldCompact != compactMode) {
            compactMode = shouldCompact;
            rebuildPengaturanGrid(shouldCompact);
            rebuildExportGrid(shouldCompact);
        }
    }

    private void setStatus(String text, boolean isError) {
        lblStatus.setText(text);
        lblStatus.setForeground(isError ? ModernColors.BADGE_RED_FG : ModernColors.TEXT_MUTED);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
