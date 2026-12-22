package model;

import com.google.gson.annotations.SerializedName;

/**
 * Model eksklusif Modul 4 untuk tabel jenis_pajak.
 */
public class JenisPajak {
    @SerializedName(value = "id", alternate = { "id_jenis_pajak", "idJenisPajak" })
    private long id;

    @SerializedName(value = "kode_pajak", alternate = { "kodePajak" })
    private String kode_pajak;

    @SerializedName(value = "nama_pajak", alternate = { "namaPajak" })
    private String nama_pajak;

    @SerializedName(value = "persentase_tarif", alternate = { "persentaseTarif", "tarif" })
    private double persentase_tarif;

    @SerializedName(value = "dasar_pengenaan", alternate = { "dasarPengenaan" })
    private String dasar_pengenaan;

    private String status;

    public JenisPajak() {}

    public JenisPajak(long id, String kodePajak, String namaPajak,
                      double persentaseTarif, String dasarPengenaan, String status) {
        this.id = id;
        this.kode_pajak = kodePajak;
        this.nama_pajak = namaPajak;
        this.persentase_tarif = persentaseTarif;
        this.dasar_pengenaan = dasarPengenaan;
        this.status = status;
    }

    public long getId() { return id; }
    public String getKodePajak() { return kode_pajak; }
    public String getNamaPajak() { return nama_pajak; }
    public double getPersentaseTarif() { return persentase_tarif; }
    public String getDasarPengenaan() {
        return dasar_pengenaan != null ? dasar_pengenaan : "harga_terbentuk";
    }
    public String getStatus() { return status != null ? status : "Aktif"; }

    public void setId(long id) { this.id = id; }
    public void setKodePajak(String kodePajak) { this.kode_pajak = kodePajak; }
    public void setNamaPajak(String namaPajak) { this.nama_pajak = namaPajak; }
    public void setPersentaseTarif(double persentaseTarif) { this.persentase_tarif = persentaseTarif; }
    public void setDasarPengenaan(String dasarPengenaan) { this.dasar_pengenaan = dasarPengenaan; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return kode_pajak + " — " + nama_pajak + " (" + persentase_tarif + "%)";
    }
}
