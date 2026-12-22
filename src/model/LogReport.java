package model;

import com.google.gson.annotations.SerializedName;

public class LogReport {
    @SerializedName(value = "id_log_report", alternate = { "id", "idLogReport" })
    private int idLogReport;

    @SerializedName(value = "jenis_laporan", alternate = { "jenisLaporan" })
    private String jenisLaporan;

    @SerializedName(value = "format_file", alternate = { "formatFile", "format" })
    private String formatFile;

    @SerializedName(value = "nama_file", alternate = { "namaFile" })
    private String namaFile;

    @SerializedName(value = "dibuat_oleh", alternate = { "dibuatOleh" })
    private String dibuatOleh;

    @SerializedName(value = "waktu_generate", alternate = { "waktuGenerate", "created_at" })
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