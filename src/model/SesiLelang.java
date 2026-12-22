package model;

import java.time.Instant;

import com.google.gson.annotations.SerializedName;

/**
 * Model eksklusif Modul 3 untuk tabel sesi_lelang (50k rows).
 * Semua nilai moneter menggunakan long (tanpa double/float).
 */
public class SesiLelang {
    @SerializedName(value = "id", alternate = { "id_sesi_lelang", "sesi_id", "sesiId" })
    private long id;

    @SerializedName(value = "id_kurasi_lot", alternate = { "idKurasiLot", "kurasi_lot_id" })
    private long id_kurasi_lot;

    @SerializedName(value = "waktu_mulai", alternate = { "waktuMulai", "start_time" })
    private Instant waktu_mulai;

    @SerializedName(value = "waktu_selesai", alternate = { "waktuSelesai", "end_time" })
    private Instant waktu_selesai;

    @SerializedName(value = "extended_until", alternate = { "extendedUntil" })
    private Instant extended_until;

    @SerializedName(value = "kelipatan_bid", alternate = { "kelipatanBid", "bid_increment" })
    private long kelipatan_bid;

    @SerializedName(value = "harga_awal", alternate = { "hargaAwal", "start_price" })
    private long harga_awal;

    @SerializedName(value = "harga_saat_ini", alternate = { "hargaSaatIni", "current_price" })
    private long harga_saat_ini;

    @SerializedName(value = "id_pemenang_sementara", alternate = { "idPemenangSementara", "winner_id" })
    private Long id_pemenang_sementara;

    @SerializedName(value = "status_sesi", alternate = { "statusSesi", "status" })
    private String status_sesi;

    @SerializedName(value = "nama_item", alternate = { "namaItem" })
    private String nama_item;

    @SerializedName(value = "kode_lot", alternate = { "kodeLot" })
    private String kode_lot;

    public SesiLelang() {}

    public long getId() { return id; }
    public long getIdKurasiLot() { return id_kurasi_lot; }
    public Instant getWaktuMulai() { return waktu_mulai; }
    public Instant getWaktuSelesai() { return waktu_selesai; }
    public Instant getExtendedUntil() { return extended_until; }
    public long getKelipatanBid() { return kelipatan_bid; }
    public long getHargaAwal() { return harga_awal; }
    public long getHargaSaatIni() { return harga_saat_ini; }
    public Long getIdPemenangSementara() { return id_pemenang_sementara; }
    public String getStatusSesi() { return status_sesi != null ? status_sesi : "Terjadwal"; }
    public String getNamaItem() { return nama_item; }
    public String getKodeLot() { return kode_lot; }

    /** Mengembalikan batas waktu efektif (extended_until jika ada, selain itu waktu_selesai). */
    public Instant getEffectiveEndTime() {
        return extended_until != null ? extended_until : waktu_selesai;
    }

    public void setId(long id) { this.id = id; }
    public void setIdKurasiLot(long idKurasiLot) { this.id_kurasi_lot = idKurasiLot; }
    public void setWaktuMulai(Instant waktuMulai) { this.waktu_mulai = waktuMulai; }
    public void setWaktuSelesai(Instant waktuSelesai) { this.waktu_selesai = waktuSelesai; }

    /**
     * Aturan anti-sniping WS: jangan pernah menimpa extended_until yang sudah ada dengan null.
     */
    public void setExtendedUntilIfNonNull(Instant candidate) {
        if (candidate != null) {
            this.extended_until = candidate;
        }
    }

    /**
     * @deprecated Gunakan {@link #setExtendedUntilIfNonNull(Instant)} untuk pembaruan realtime WS
     *             agar nilai {@code extended_until} yang sudah ada tidak pernah tertimpa {@code null}.
     */
    @Deprecated
    public void setExtendedUntil(Instant extendedUntil) { this.extended_until = extendedUntil; }
    public void setKelipatanBid(long kelipatanBid) { this.kelipatan_bid = kelipatanBid; }
    public void setHargaAwal(long hargaAwal) { this.harga_awal = hargaAwal; }
    public void setHargaSaatIni(long hargaSaatIni) { this.harga_saat_ini = hargaSaatIni; }
    public void setIdPemenangSementara(Long idPemenangSementara) { this.id_pemenang_sementara = idPemenangSementara; }
    public void setStatusSesi(String statusSesi) { this.status_sesi = statusSesi; }
    public void setNamaItem(String namaItem) { this.nama_item = namaItem; }
    public void setKodeLot(String kodeLot) { this.kode_lot = kodeLot; }

    @Override
    public String toString() {
        String label = "Sesi #" + id + " (Lot #" + id_kurasi_lot + ")";
        if (nama_item != null && !nama_item.isBlank()) {
            label += " - " + nama_item;
        }
        return label;
    }
}
