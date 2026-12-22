package model;

import java.time.Instant;

import com.google.gson.annotations.SerializedName;

/**
 * Representasi flattened dari GET /api/v1/auctions/{id}.
 * PENTING: Backend Go menghilangkan field "id" karena struct embedding collision,
 * sehingga sesiId WAJIB selalu dipertahankan dari list/URL parameter di sisi client.
 */
public class SesiDetail {
    @SerializedName(value = "sesi_id", alternate = { "id_sesi_lelang", "sesiId" })
    private long sesiId;

    @SerializedName(value = "id_kurasi_lot", alternate = { "idKurasiLot" })
    private long id_kurasi_lot;

    @SerializedName(value = "id_item", alternate = { "idItem" })
    private long id_item;

    @SerializedName(value = "kode_item", alternate = { "kodeItem" })
    private String kode_item;

    @SerializedName(value = "nama_item", alternate = { "namaItem" })
    private String nama_item;

    @SerializedName(value = "nama_seller", alternate = { "namaSeller" })
    private String nama_seller;

    @SerializedName(value = "nama_kategori", alternate = { "namaKategori" })
    private String nama_kategori;

    @SerializedName(value = "nama_platform", alternate = { "namaPlatform" })
    private String nama_platform;

    @SerializedName(value = "nama_rarity", alternate = { "namaRarity" })
    private String nama_rarity;

    @SerializedName(value = "waktu_mulai", alternate = { "waktuMulai" })
    private Instant waktu_mulai;

    @SerializedName(value = "waktu_selesai", alternate = { "waktuSelesai" })
    private Instant waktu_selesai;

    @SerializedName(value = "extended_until", alternate = { "extendedUntil" })
    private Instant extended_until;

    @SerializedName(value = "harga_awal", alternate = { "hargaAwal", "harga_dasar" })
    private long harga_awal;

    @SerializedName(value = "kelipatan_bid", alternate = { "kelipatanBid" })
    private long kelipatan_bid;

    @SerializedName(value = "harga_saat_ini", alternate = { "hargaSaatIni" })
    private long harga_saat_ini;

    @SerializedName(value = "id_pemenang_sementara", alternate = { "idPemenangSementara" })
    private Long id_pemenang_sementara;

    @SerializedName(value = "nama_pemenang", alternate = { "namaPemenang", "pemenang_sementara" })
    private String nama_pemenang;

    @SerializedName(value = "jumlah_bid", alternate = { "jumlahBid", "total_bid" })
    private int jumlah_bid;

    @SerializedName(value = "status_sesi", alternate = { "statusSesi", "status" })
    private String status_sesi;

    public SesiDetail() {}

    public long getSesiId() { return sesiId; }
    public void setSesiId(long sesiId) { this.sesiId = sesiId; }

    public long getIdKurasiLot() { return id_kurasi_lot; }
    public void setIdKurasiLot(long idKurasiLot) { this.id_kurasi_lot = idKurasiLot; }

    public long getIdItem() { return id_item; }
    public String getKodeItem() { return kode_item; }
    public String getNamaItem() { return nama_item; }
    public String getNamaSeller() { return nama_seller; }
    public String getNamaKategori() { return nama_kategori; }
    public String getNamaPlatform() { return nama_platform; }
    public String getNamaRarity() { return nama_rarity; }

    public Instant getWaktuMulai() { return waktu_mulai; }
    public void setWaktuMulai(Instant waktuMulai) { this.waktu_mulai = waktuMulai; }

    public Instant getWaktuSelesai() { return waktu_selesai; }
    public void setWaktuSelesai(Instant waktuSelesai) { this.waktu_selesai = waktuSelesai; }

    public Instant getExtendedUntil() { return extended_until; }
    public void setExtendedUntilIfNonNull(Instant candidate) {
        if (candidate != null) {
            this.extended_until = candidate;
        }
    }

    public Instant getEffectiveEndTime() {
        return extended_until != null ? extended_until : waktu_selesai;
    }

    public long getHargaAwal() { return harga_awal; }
    public void setHargaAwal(long hargaAwal) { this.harga_awal = hargaAwal; }

    public long getKelipatanBid() { return kelipatan_bid; }
    public void setKelipatanBid(long kelipatanBid) { this.kelipatan_bid = kelipatanBid; }

    public long getHargaSaatIni() { return harga_saat_ini; }
    public void setHargaSaatIni(long hargaSaatIni) { this.harga_saat_ini = hargaSaatIni; }

    public Long getIdPemenangSementara() { return id_pemenang_sementara; }
    public void setIdPemenangSementara(Long idPemenangSementara) { this.id_pemenang_sementara = idPemenangSementara; }

    public String getNamaPemenang() { return nama_pemenang; }
    public int getJumlahBid() { return jumlah_bid; }

    public String getStatusSesi() { return status_sesi != null ? status_sesi : "Terjadwal"; }
    public void setStatusSesi(String statusSesi) { this.status_sesi = statusSesi; }

    public static SesiDetail fromSesi(SesiLelang sesi) {
        SesiDetail d = new SesiDetail();
        if (sesi == null) return d;
        d.sesiId = sesi.getId();
        d.id_kurasi_lot = sesi.getIdKurasiLot();
        d.nama_item = sesi.getNamaItem();
        d.waktu_mulai = sesi.getWaktuMulai();
        d.waktu_selesai = sesi.getWaktuSelesai();
        d.extended_until = sesi.getExtendedUntil();
        d.harga_awal = sesi.getHargaAwal();
        d.kelipatan_bid = sesi.getKelipatanBid();
        d.harga_saat_ini = sesi.getHargaSaatIni();
        d.id_pemenang_sementara = sesi.getIdPemenangSementara();
        d.status_sesi = sesi.getStatusSesi();
        return d;
    }
}
