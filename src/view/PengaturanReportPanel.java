package view;

import api.Modul56ApiClient;
import controller.PengaturanReportController;
import model.LogReport;
import model.PengaturanSistem;
import worker.ReportExportWorker;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PengaturanReportPanel extends JPanel {
    private final PengaturanReportController controller;
    private final DefaultTableModel modelPengaturan;
    private final DefaultTableModel modelLogReport;
    private final JTable tblPengaturan;

    private final JTextField txtNilaiBaru = new JTextField(20);
    private final JTextField txtDibuatOleh = new JTextField("Daffa", 12);
    private final JLabel lblStatus = new JLabel("Siap.");
    private List<PengaturanSistem> daftarPengaturan = new ArrayList<>();

    public PengaturanReportPanel() {
        this(new Modul56ApiClient());
    }

    public PengaturanReportPanel(Modul56ApiClient apiClient) {
        this.controller = new PengaturanReportController(apiClient);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header
        JPanel topBar = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Modul 6 — Pengaturan Sistem & Generate Report");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        topBar.add(title, BorderLayout.WEST);

        JButton btnRefresh = new JButton("Refresh Data");
        btnRefresh.addActionListener(e -> loadData());
        topBar.add(btnRefresh, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Models
        modelPengaturan = createReadOnlyModel("ID", "Kunci", "Nilai", "Keterangan", "Diperbarui Pada");
        modelLogReport = createReadOnlyModel("ID Log", "Jenis Laporan", "Format", "Nama File", "Dibuat Oleh", "Waktu");
        tblPengaturan = new JTable(modelPengaturan);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Pengaturan Sistem", buildPengaturanTab());
        tabs.addTab("Generate Report (4 CSV)", buildReportTab());
        add(tabs, BorderLayout.CENTER);

        add(lblStatus, BorderLayout.SOUTH);
    }

    private JPanel buildPengaturanTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(tblPengaturan), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.setBorder(BorderFactory.createTitledBorder("Ubah Nilai Pengaturan Terpilih"));
        form.add(new JLabel("Nilai Baru:"));
        form.add(txtNilaiBaru);
        JButton btnSimpan = new JButton("Simpan Perubahan");
        btnSimpan.addActionListener(e -> simpanPengaturanTerpilih());
        form.add(btnSimpan);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReportTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        JPanel exportBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        exportBar.setBorder(BorderFactory.createTitledBorder("Export Laporan (SwingWorker — Non-Blocking)"));
        exportBar.add(new JLabel("Oleh:"));
        exportBar.add(txtDibuatOleh);

        JButton btnBid = new JButton("1. Laporan Riwayat Bid");
        JButton btnFlash = new JButton("2. Laporan Flash Sale");
        JButton btnEscrow = new JButton("3. Laporan Mutasi Escrow");
        JButton btnNotif = new JButton("4. Laporan Notifikasi Live");

        btnBid.addActionListener(e -> export(ReportExportWorker.LAPORAN_RIWAYAT_BID));
        btnFlash.addActionListener(e -> export(ReportExportWorker.LAPORAN_FLASH_SALE));
        btnEscrow.addActionListener(e -> export(ReportExportWorker.LAPORAN_ESCROW));
        btnNotif.addActionListener(e -> export(ReportExportWorker.LAPORAN_NOTIFIKASI));

        exportBar.add(btnBid);
        exportBar.add(btnFlash);
        exportBar.add(btnEscrow);
        exportBar.add(btnNotif);

        panel.add(exportBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(modelLogReport)), BorderLayout.CENTER);
        return panel;
    }

    private DefaultTableModel createReadOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public void loadData() {
        controller.loadPengaturan(list -> {
            daftarPengaturan = list;
            modelPengaturan.setRowCount(0);
            for (PengaturanSistem p : list) {
                modelPengaturan.addRow(new Object[]{
                        p.getIdPengaturan(), p.getKunci(), p.getNilai(), p.getKeterangan(), p.getDiperbaruiPada()
                });
            }
            lblStatus.setText("Pengaturan dimuat: " + list.size() + " baris.");
        }, err -> showError("Gagal memuat pengaturan: " + err.getMessage()));

        controller.loadLogReport(100, list -> {
            modelLogReport.setRowCount(0);
            for (LogReport l : list) {
                modelLogReport.addRow(new Object[]{
                        l.getIdLogReport(), l.getJenisLaporan(), l.getFormatFile(),
                        l.getNamaFile(), l.getDibuatOleh(), l.getWaktuGenerate()
                });
            }
        }, err -> showError("Gagal memuat log report: " + err.getMessage()));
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
        controller.simpanPengaturan(target, saved -> {
            lblStatus.setText("Pengaturan '" + saved.getKunci() + "' berhasil disimpan.");
            txtNilaiBaru.setText("");
            loadData();
        }, err -> showError("Gagal menyimpan pengaturan: " + err.getMessage()));
    }

    private void export(String jenisLaporan) {
        String oleh = txtDibuatOleh.getText().trim();
        if (oleh.isEmpty()) oleh = "System";
        lblStatus.setText("Mengexport " + jenisLaporan + "...");
        controller.exportLaporan(jenisLaporan, oleh, file -> {
            lblStatus.setText("Berhasil disimpan: " + file.getName());
            JOptionPane.showMessageDialog(this, "Laporan tersimpan di:\n" + file.getAbsolutePath());
            loadData();
        }, err -> {
            lblStatus.setText("Export gagal.");
            showError("Gagal export laporan: " + err.getMessage());
        });
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}