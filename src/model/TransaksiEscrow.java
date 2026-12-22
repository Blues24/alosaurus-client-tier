package model;

import java.time.Instant;

import com.google.gson.annotations.SerializedName;

/**
 * Model eksklusif Modul 4 untuk tabel transaksi_escrow (500k rows).
 * Seluruh nominal IDR wajib menggunakan long (tanpa double/float).
 */
public class TransaksiEscrow {
    @SerializedName(value = "id", alternate = { "id_transaksi", "id_transaksi_escrow", "idTransaksi" })
    private long id;

    @SerializedName(value = "kode_transaksi", alternate = { "kodeTransaksi" })
    private String kode_transaksi;

    @SerializedName(value = "id_sesi_lelang", alternate = { "idSesiLelang", "sesi_id" })
    private long id_sesi_lelang;

    @SerializedName(value = "id_bidder", alternate = { "idBidder", "bidder_id" })
    private long id_bidder;

    @SerializedName(value = "id_metode_pembayaran", alternate = { "idMetodePembayaran" })
    private long id_metode_pembayaran;

    @SerializedName(value = "id_jenis_pajak", alternate = { "idJenisPajak" })
    private long id_jenis_pajak;

    @SerializedName(value = "harga_terbentuk", alternate = { "hargaTerbentuk" })
    private long harga_terbentuk;

    @SerializedName(value = "biaya_aplikasi", alternate = { "biayaAplikasi" })
    private long biaya_aplikasi;

    @SerializedName(value = "nominal_pajak", alternate = { "nominalPajak" })
    private long nominal_pajak;

    @SerializedName(value = "total_bayar_bidder", alternate = { "totalBayarBidder" })
    private long total_bayar_bidder;

    @SerializedName(value = "dana_bersih_seller", alternate = { "danaBersihSeller" })
    private long dana_bersih_seller;

    @SerializedName(value = "waktu_transaksi", alternate = { "waktuTransaksi", "created_at" })
    private Instant waktu_transaksi;

    @SerializedName(value = "status_serah_terima", alternate = { "statusSerahTerima", "status" })
    private String status_serah_terima;

    @SerializedName(value = "catatan_transaksi", alternate = { "catatanTransaksi", "catatan" })
    private String catatan_transaksi;

    public TransaksiEscrow() {}

    public long getId() { return id; }
    public String getKodeTransaksi() { return kode_transaksi; }
    public long getIdSesiLelang() { return id_sesi_lelang; }
    public long getIdBidder() { return id_bidder; }
    public long getIdMetodePembayaran() { return id_metode_pembayaran; }
    public long getIdJenisPajak() { return id_jenis_pajak; }
    public long getHargaTerbentuk() { return harga_terbentuk; }
    public long getBiayaAplikasi() { return biaya_aplikasi; }
    public long getNominalPajak() { return nominal_pajak; }
    public long getTotalBayarBidder() { return total_bayar_bidder; }
    public long getDanaBersihSeller() { return dana_bersih_seller; }
    public Instant getWaktuTransaksi() { return waktu_transaksi; }
    public String getStatusSerahTerima() { return status_serah_terima != null ? status_serah_terima : "Pending"; }
    public String getCatatanTransaksi() { return catatan_transaksi; }

    public void setId(long id) { this.id = id; }
    public void setKodeTransaksi(String kodeTransaksi) { this.kode_transaksi = kodeTransaksi; }
    public void setIdSesiLelang(long idSesiLelang) { this.id_sesi_lelang = idSesiLelang; }
    public void setIdBidder(long idBidder) { this.id_bidder = idBidder; }
    public void setIdMetodePembayaran(long idMetodePembayaran) { this.id_metode_pembayaran = idMetodePembayaran; }
    public void setIdJenisPajak(long idJenisPajak) { this.id_jenis_pajak = idJenisPajak; }
    public void setHargaTerbentuk(long hargaTerbentuk) { this.harga_terbentuk = hargaTerbentuk; }
    public void setBiayaAplikasi(long biayaAplikasi) { this.biaya_aplikasi = biayaAplikasi; }
    public void setNominalPajak(long nominalPajak) { this.nominal_pajak = nominalPajak; }
    public void setTotalBayarBidder(long totalBayarBidder) { this.total_bayar_bidder = totalBayarBidder; }
    public void setDanaBersihSeller(long danaBersihSeller) { this.dana_bersih_seller = danaBersihSeller; }
    public void setWaktuTransaksi(Instant waktuTransaksi) { this.waktu_transaksi = waktuTransaksi; }
    public void setStatusSerahTerima(String statusSerahTerima) { this.status_serah_terima = statusSerahTerima; }
    public void setCatatanTransaksi(String catatanTransaksi) { this.catatan_transaksi = catatanTransaksi; }
}
