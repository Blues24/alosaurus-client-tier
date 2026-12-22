package model;

import com.google.gson.annotations.SerializedName;

import util.RupiahFormatter;

/**
 * Model eksklusif Modul 4 untuk tabel metode_pembayaran.
 * biaya_layanan_tetap wajib disimpan sebagai long (IDR murni).
 */
public class MetodePembayaran {
    @SerializedName(value = "id", alternate = { "id_metode_pembayaran", "idMetodePembayaran" })
    private long id;

    @SerializedName(value = "nama_metode", alternate = { "namaMetode" })
    private String nama_metode;

    @SerializedName(value = "kategori_metode", alternate = { "kategoriMetode" })
    private String kategori_metode;

    @SerializedName(value = "biaya_layanan_tetap", alternate = { "biayaLayananTetap", "biaya_admin" })
    private long biaya_layanan_tetap;

    private String status;

    public MetodePembayaran() {}

    public MetodePembayaran(long id, String namaMetode, String kategoriMetode,
                            long biayaLayananTetap, String status) {
        this.id = id;
        this.nama_metode = namaMetode;
        this.kategori_metode = kategoriMetode;
        this.biaya_layanan_tetap = biayaLayananTetap;
        this.status = status;
    }

    public long getId() { return id; }
    public String getNamaMetode() { return nama_metode; }
    public String getKategoriMetode() { return kategori_metode; }
    public long getBiayaLayananTetap() { return biaya_layanan_tetap; }
    public String getStatus() { return status != null ? status : "Aktif"; }

    public void setId(long id) { this.id = id; }
    public void setNamaMetode(String namaMetode) { this.nama_metode = namaMetode; }
    public void setKategoriMetode(String kategoriMetode) { this.kategori_metode = kategoriMetode; }
    public void setBiayaLayananTetap(long biayaLayananTetap) { this.biaya_layanan_tetap = biayaLayananTetap; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return nama_metode + " (" + RupiahFormatter.format(biaya_layanan_tetap) + ")";
    }
}
