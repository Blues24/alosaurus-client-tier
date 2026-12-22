package worker;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

import api.Modul56ApiClient;
import model.KlaimFlashSale;
import model.LogReport;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.RiwayatBid;

public class ReportExportWorker extends SwingWorker<File, Integer> {
    public static final String LAPORAN_RIWAYAT_BID = "Lelang Tertinggi & Riwayat Bid";
    public static final String LAPORAN_FLASH_SALE = "Penjualan & Klaim Flash Sale";
    public static final String LAPORAN_ESCROW = "Mutasi & Saldo Escrow";
    public static final String LAPORAN_NOTIFIKASI = "Log Aktivitas & Notifikasi Live";

    private static final int EXPORT_LIMIT = 500;

    private final Modul56ApiClient apiClient;
    private final String jenisLaporan;
    private final String dibuatOleh;
    private final File outputDir;
    private final Consumer<File> onSuccess;
    private final Consumer<Throwable> onError;

    public ReportExportWorker(Modul56ApiClient apiClient, String jenisLaporan, String dibuatOleh,
                              Consumer<File> onSuccess, Consumer<Throwable> onError) {
        this(apiClient, jenisLaporan, dibuatOleh, new File("reports"), onSuccess, onError);
    }

    public ReportExportWorker(Modul56ApiClient apiClient, String jenisLaporan, String dibuatOleh,
                              File outputDir, Consumer<File> onSuccess, Consumer<Throwable> onError) {
        this.apiClient = apiClient;
        this.jenisLaporan = jenisLaporan;
        this.dibuatOleh = dibuatOleh;
        this.outputDir = outputDir != null ? outputDir : new File("reports");
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected File doInBackground() throws Exception {
        setProgress(10);

        // Fetch data dulu sebelum membuat file agar gagal API tidak meninggalkan CSV kosong
        String header;
        List<?> rows;
        if (LAPORAN_RIWAYAT_BID.equals(jenisLaporan)) {
            rows = apiClient.getRiwayatBid(EXPORT_LIMIT);
            header = "id_riwayat_bid,id_sesi_lelang,id_bidder,nominal_bid,status_bid,waktu_bid\n";
        } else if (LAPORAN_FLASH_SALE.equals(jenisLaporan)) {
            rows = apiClient.getKlaimFlashSale(EXPORT_LIMIT);
            header = "id_klaim,id_item,id_bidder,jumlah_klaim,harga_klaim,status_klaim,waktu_klaim\n";
        } else if (LAPORAN_ESCROW.equals(jenisLaporan)) {
            rows = apiClient.getMutasiEscrow(EXPORT_LIMIT);
            header = "id_mutasi,id_bidder,jenis_mutasi,nominal,saldo_akhir,keterangan,waktu_mutasi\n";
        } else if (LAPORAN_NOTIFIKASI.equals(jenisLaporan)) {
            rows = apiClient.getNotifikasiLive(EXPORT_LIMIT);
            header = "id_notifikasi,jenis_event,pesan,target_bidder,status_baca,waktu_kirim\n";
        } else {
            throw new IllegalArgumentException("Jenis laporan tidak dikenal: " + jenisLaporan);
        }

        setProgress(40);
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IllegalStateException("Gagal membuat folder output: " + outputDir.getAbsolutePath());
        }

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String slug = jenisLaporan.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        File outFile = new File(outputDir, "laporan_" + slug + "_" + ts + ".csv");

        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8))) {
            // BOM agar rapi saat dibuka di Microsoft Excel
            w.write('\ufeff');
            w.write(header);

            int total = rows.size();
            for (int i = 0; i < total; i++) {
                if (isCancelled()) {
                    throw new InterruptedException("Export dibatalkan oleh pengguna.");
                }
                Object item = rows.get(i);
                w.write(formatRow(item));
                if (total > 0 && (i % 10 == 0 || i == total - 1)) {
                    int pct = 40 + (int) (((i + 1) / (double) total) * 45);
                    setProgress(Math.min(85, pct));
                }
            }
        } catch (Exception ex) {
            if (outFile.exists()) {
                outFile.delete();
            }
            throw ex;
        }

        setProgress(90);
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

    private String formatRow(Object item) {
        if (item instanceof RiwayatBid b) {
            return b.getIdRiwayatBid() + "," + b.getIdSesiLelang() + "," + b.getIdBidder() + ","
                    + b.getNominalBid() + "," + csv(b.getStatusBid()) + "," + csv(b.getWaktuBid()) + "\n";
        }
        if (item instanceof KlaimFlashSale k) {
            return k.getIdKlaim() + "," + k.getIdItem() + "," + k.getIdBidder() + ","
                    + k.getJumlahKlaim() + "," + k.getHargaKlaim() + ","
                    + csv(k.getStatusKlaim()) + "," + csv(k.getWaktuKlaim()) + "\n";
        }
        if (item instanceof MutasiEscrow m) {
            return m.getIdMutasi() + "," + m.getIdBidder() + "," + csv(m.getJenisMutasi()) + ","
                    + m.getNominal() + "," + m.getSaldoAkhir() + ","
                    + csv(m.getKeterangan()) + "," + csv(m.getWaktuMutasi()) + "\n";
        }
        NotifikasiLive n = (NotifikasiLive) item;
        return n.getIdNotifikasi() + "," + csv(n.getJenisEvent()) + "," + csv(n.getPesan()) + ","
                + (n.getTargetBidder() != null ? n.getTargetBidder() : "") + ","
                + csv(n.getStatusBaca()) + "," + csv(n.getWaktuKirim()) + "\n";
    }

    private String csv(String value) {
        if (value == null) return "";
        String safe = value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                safe = "'" + safe;
            }
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    @Override
    protected void done() {
        if (isCancelled()) {
            if (onError != null) {
                onError.accept(new InterruptedException("Export dibatalkan."));
            }
            return;
        }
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