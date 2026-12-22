package model;

import com.google.gson.annotations.SerializedName;

public class LogReport {
    @SerializedName("id_log_report")
    private int idLogReport;

    @SerializedName("jenis_laporan")
    private String jenisLaporan;

    @SerializedName("format_file")
    private String formatFile;

    @SerializedName("nama_file")
    private String namaFile;

    @SerializedName("dibuat_oleh")
    private String dibuatOleh;

    @SerializedName("waktu_generate")
    private String waktuGenerate;

    public LogReport() {}

    public LogReport(int idLogReport, String jenisLaporan, String formatFile,
                     String namaFile, String dibuatOleh, String waktuGenerate) {
        this.idLogReport = idLogReport;
        this.jenisLaporan = jenisLaporan;
        this.formatFile = formatFile;
        this.namaFile = namaFile;
        this.dibuatOleh = dibuatOleh;
        this.waktuGenerate = waktuGenerate;
    }

    public int getIdLogReport() { return idLogReport; }
    public void setIdLogReport(int idLogReport) { this.idLogReport = idLogReport; }

    public String getJenisLaporan() { return jenisLaporan; }
    public void setJenisLaporan(String jenisLaporan) { this.jenisLaporan = jenisLaporan; }

    public String getFormatFile() { return formatFile; }
    public void setFormatFile(String formatFile) { this.formatFile = formatFile; }

    public String getNamaFile() { return namaFile; }
    public void setNamaFile(String namaFile) { this.namaFile = namaFile; }

    public String getDibuatOleh() { return dibuatOleh; }
    public void setDibuatOleh(String dibuatOleh) { this.dibuatOleh = dibuatOleh; }

    public String getWaktuGenerate() { return waktuGenerate; }
    public void setWaktuGenerate(String waktuGenerate) { this.waktuGenerate = waktuGenerate; }
}