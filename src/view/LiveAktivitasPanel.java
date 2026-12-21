package view;

import api.AlosaurusWebSocketClient;
import api.Modul56ApiClient;
import com.google.gson.JsonObject;
import controller.LiveAktivitasController;
import model.KlaimFlashSale;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LiveAktivitasPanel extends JPanel {
    private static final String DEFAULT_WS_URL = "ws://localhost:3000";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final LiveAktivitasController controller;

    private final JLabel lblStatusWs = new JLabel("WebSocket: Belum Terhubung");
    private final DefaultTableModel modelBid;
    private final DefaultTableModel modelKlaim;
    private final DefaultTableModel modelNotif;
    private final DefaultTableModel modelEscrow;

    private final JTextField txtSesiId = new JTextField("1", 5);
    private final JTextField txtBidderId = new JTextField("1", 5);
    private final JTextField txtNominalBid = new JTextField("1000000", 10);

    public LiveAktivitasPanel() {
        this(new Modul56ApiClient());
    }

    public LiveAktivitasPanel(Modul56ApiClient apiClient) {
        this.controller = new LiveAktivitasController(apiClient);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header bar
        JPanel topBar = new JPanel(new BorderLayout(8, 4));
        JLabel title = new JLabel("Modul 5 — Aktivitas Live & Mutasi Escrow");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        topBar.add(title, BorderLayout.WEST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnConnectWs = new JButton("Hubungkan WS");
        JButton btnRefresh = new JButton("Refresh Data");
        rightControls.add(lblStatusWs);
        rightControls.add(btnConnectWs);
        rightControls.add(btnRefresh);
        topBar.add(rightControls, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Tab models
        modelBid = createReadOnlyModel("ID Bid", "ID Sesi", "ID Bidder", "Nominal Bid", "Status", "Waktu Bid");
        modelKlaim = createReadOnlyModel("ID Klaim", "ID Item", "ID Bidder", "Jumlah", "Harga Klaim", "Status", "Waktu");
        modelNotif = createReadOnlyModel("ID Notif", "Jenis Event", "Pesan", "Target Bidder", "Status", "Waktu");
        modelEscrow = createReadOnlyModel("ID Mutasi", "ID Bidder", "Jenis Mutasi", "Nominal", "Saldo Akhir", "Keterangan", "Waktu");

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Riwayat Bid (Live)", buildBidTab());
        tabs.addTab("Klaim Flash Sale", new JScrollPane(new JTable(modelKlaim)));
        tabs.addTab("Notifikasi Live", new JScrollPane(new JTable(modelNotif)));
        tabs.addTab("Mutasi Escrow", new JScrollPane(new JTable(modelEscrow)));
        add(tabs, BorderLayout.CENTER);

        // Listeners
        btnConnectWs.addActionListener(e -> connectWebSocket());
        btnRefresh.addActionListener(e -> loadSemuaData());
    }

    private JPanel buildBidTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(new JTable(modelBid)), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.setBorder(BorderFactory.createTitledBorder("Kirim Bid Baru (Tes Realtime)"));
        form.add(new JLabel("ID Sesi:"));
        form.add(txtSesiId);
        form.add(new JLabel("ID Bidder:"));
        form.add(txtBidderId);
        form.add(new JLabel("Nominal:"));
        form.add(txtNominalBid);
        JButton btnKirim = new JButton("Kirim Bid");
        form.add(btnKirim);

        btnKirim.addActionListener(e -> kirimBidBaru());
        panel.add(form, BorderLayout.SOUTH);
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

    private void connectWebSocket() {
        controller.connectWebSocket(DEFAULT_WS_URL, new AlosaurusWebSocketClient.EventListener() {
            @Override
            public void onConnected() {
                lblStatusWs.setText("WebSocket: Terhubung");
            }

            @Override
            public void onDisconnected(String reason) {
                lblStatusWs.setText("WebSocket: Terputus");
            }

            @Override
            public void onEvent(String eventType, JsonObject payload) {
                String now = LocalDateTime.now().format(FMT);
                if ("bid_baru".equals(eventType)) {
                    modelBid.insertRow(0, new Object[]{
                            getInt(payload, "id_riwayat_bid"),
                            getInt(payload, "id_sesi_lelang"),
                            getInt(payload, "id_bidder"),
                            getDouble(payload, "nominal_bid"),
                            getStr(payload, "status_bid", "Masuk"),
                            getStr(payload, "waktu_bid", now)
                    });
                } else if ("klaim_flash_sale".equals(eventType)) {
                    modelKlaim.insertRow(0, new Object[]{
                            getInt(payload, "id_klaim"),
                            getInt(payload, "id_item"),
                            getInt(payload, "id_bidder"),
                            getInt(payload, "jumlah_klaim"),
                            getDouble(payload, "harga_klaim"),
                            getStr(payload, "status_klaim", "Berhasil"),
                            getStr(payload, "waktu_klaim", now)
                    });
                } else {
                    modelNotif.insertRow(0, new Object[]{
                            getInt(payload, "id_notifikasi"),
                            eventType,
                            getStr(payload, "pesan", payload.toString()),
                            getStr(payload, "target_bidder", "Semua"),
                            getStr(payload, "status_baca", "Belum Dibaca"),
                            getStr(payload, "waktu_kirim", now)
                    });
                }
            }

            @Override
            public void onError(String message) {
                lblStatusWs.setText("WebSocket Error");
            }
        });
    }

    public void loadSemuaData() {
        controller.loadRiwayatBid(100, list -> {
            modelBid.setRowCount(0);
            for (RiwayatBid b : list) {
                modelBid.addRow(new Object[]{
                        b.getIdRiwayatBid(), b.getIdSesiLelang(), b.getIdBidder(),
                        b.getNominalBid(), b.getStatusBid(), b.getWaktuBid()
                });
            }
        }, err -> showError("Gagal memuat riwayat bid: " + err.getMessage()));

        controller.loadKlaimFlashSale(100, list -> {
            modelKlaim.setRowCount(0);
            for (KlaimFlashSale k : list) {
                modelKlaim.addRow(new Object[]{
                        k.getIdKlaim(), k.getIdItem(), k.getIdBidder(),
                        k.getJumlahKlaim(), k.getHargaKlaim(), k.getStatusKlaim(), k.getWaktuKlaim()
                });
            }
        }, err -> showError("Gagal memuat klaim flash sale: " + err.getMessage()));

        controller.loadNotifikasiLive(100, list -> {
            modelNotif.setRowCount(0);
            for (NotifikasiLive n : list) {
                modelNotif.addRow(new Object[]{
                        n.getIdNotifikasi(), n.getJenisEvent(), n.getPesan(),
                        n.getTargetBidder(), n.getStatusBaca(), n.getWaktuKirim()
                });
            }
        }, err -> showError("Gagal memuat notifikasi live: " + err.getMessage()));

        controller.loadMutasiEscrow(100, list -> {
            modelEscrow.setRowCount(0);
            for (MutasiEscrow m : list) {
                modelEscrow.addRow(new Object[]{
                        m.getIdMutasi(), m.getIdBidder(), m.getJenisMutasi(),
                        m.getNominal(), m.getSaldoAkhir(), m.getKeterangan(), m.getWaktuMutasi()
                });
            }
        }, err -> showError("Gagal memuat mutasi escrow: " + err.getMessage()));
    }

    private void kirimBidBaru() {
        try {
            RiwayatBid bid = new RiwayatBid(
                    0,
                    Integer.parseInt(txtSesiId.getText().trim()),
                    Integer.parseInt(txtBidderId.getText().trim()),
                    Double.parseDouble(txtNominalBid.getText().trim()),
                    "Tertinggi",
                    LocalDateTime.now().format(FMT)
            );
            controller.kirimBid(bid, saved -> {
                JOptionPane.showMessageDialog(this, "Bid berhasil dikirim!");
                loadSemuaData();
            }, err -> showError("Gagal mengirim bid: " + err.getMessage()));
        } catch (NumberFormatException ex) {
            showError("Pastikan ID Sesi, ID Bidder, dan Nominal berupa angka.");
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private int getInt(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsInt() : 0;
    }

    private double getDouble(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : 0.0;
    }

    private String getStr(JsonObject o, String k, String def) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def;
    }
}