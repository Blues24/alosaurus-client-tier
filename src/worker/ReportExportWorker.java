package worker;

import api.Modul56ApiClient;
import model.KlaimFlashSale;
import model.LogReport;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;

import javax.swing.SwingWorker;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

public class ReportExportWorker extends SwingWorker<File, Integer> {
    public static final String LAPORAN_RIWAYAT_BID = "Lelang Tertinggi & Riwayat Bid";
    public static final String LAPORAN_FLASH_SALE = "Penjualan & Klaim Flash Sale";
    public static final String LAPORAN_ESCROW = "Mutasi & Saldo Escrow";
    public static final String LAPORAN_NOTIFIKASI = "Log Aktivitas & Notifikasi Live";

    private final Modul56ApiClient apiClient;
    private final String jenisLaporan;
    private final String dibuatOleh;
    private final Consumer<File> onSuccess;
    private final Consumer<Throwable> onError;

    public ReportExportWorker(Modul56ApiClient apiClient, String jenisLaporan, String dibuatOleh,
                              Consumer<File> onSuccess, Consumer<Throwable> onError) {
        this.apiClient = apiClient;
        this.jenisLaporan = jenisLaporan;
        this.dibuatOleh = dibuatOleh;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected File doInBackground() throws Exception {
        File dir = new File("reports");
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String slug = jenisLaporan.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        File outFile = new File(dir, "laporan_" + slug + "_" + ts + ".csv");

        setProgress(20);
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8))) {
            // BOM agar rapi saat dibuka di Microsoft Excel
            w.write('\ufeff');

            if (LAPORAN_RIWAYAT_BID.equals(jenisLaporan)) {
                List<RiwayatBid> data = apiClient.getRiwayatBid(500);
                w.write("id_riwayat_bid,id_sesi_lelang,id_bidder,nominal_bid,status_bid,waktu_bid\n");
                for (RiwayatBid b : data) {
                    w.write(b.getIdRiwayatBid() + "," + b.getIdSesiLelang() + "," + b.getIdBidder() + ","
                            + b.getNominalBid() + "," + csv(b.getStatusBid()) + "," + csv(b.getWaktuBid()) + "\n");
                }
            } else if (LAPORAN_FLASH_SALE.equals(jenisLaporan)) {
                List<KlaimFlashSale> data = apiClient.getKlaimFlashSale(500);
                w.write("id_klaim,id_item,id_bidder,jumlah_klaim,harga_klaim,status_klaim,waktu_klaim\n");
                for (KlaimFlashSale k : data) {
                    w.write(k.getIdKlaim() + "," + k.getIdItem() + "," + k.getIdBidder() + ","
                            + k.getJumlahKlaim() + "," + k.getHargaKlaim() + ","
                            + csv(k.getStatusKlaim()) + "," + csv(k.getWaktuKlaim()) + "\n");
                }
            } else if (LAPORAN_ESCROW.equals(jenisLaporan)) {
                List<MutasiEscrow> data = apiClient.getMutasiEscrow(500);
                w.write("id_mutasi,id_bidder,jenis_mutasi,nominal,saldo_akhir,keterangan,waktu_mutasi\n");
                for (MutasiEscrow m : data) {
                    w.write(m.getIdMutasi() + "," + m.getIdBidder() + "," + csv(m.getJenisMutasi()) + ","
                            + m.getNominal() + "," + m.getSaldoAkhir() + ","
                            + csv(m.getKeterangan()) + "," + csv(m.getWaktuMutasi()) + "\n");
                }
            } else {
                List<NotifikasiLive> data = apiClient.getNotifikasiLive(500);
                w.write("id_notifikasi,jenis_event,pesan,target_bidder,status_baca,waktu_kirim\n");
                for (NotifikasiLive n : data) {
                    w.write(n.getIdNotifikasi() + "," + csv(n.getJenisEvent()) + "," + csv(n.getPesan()) + ","
                            + (n.getTargetBidder() != null ? n.getTargetBidder() : "") + ","
                            + csv(n.getStatusBaca()) + "," + csv(n.getWaktuKirim()) + "\n");
                }
            }
        }

        setProgress(85);
        // Catat riwayat export ke tabel log_report via REST API
        try {
            LogReport log = new LogReport(
                    0,
                    jenisLaporan,
                    "CSV",
                    outFile.getName(),
                    dibuatOleh,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            );
            apiClient.createLogReport(log);
        } catch (Exception ignored) {
            // Export tetap dianggap berhasil walau pencatatan log server sedang offline
        }
        setProgress(100);
        return outFile;
    }

    private String csv(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    @Override
    protected void done() {
        try {
            File file = get();
            if (onSuccess != null) {
                onSuccess.accept(file);
            }
        } catch (Exception ex) {
            if (onError != null) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                onError.accept(cause);
            }
        }
    }
}