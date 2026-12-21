package model;

public class UserTransaction {
    private long id;
    private String kode_transaksi;
    private long id_sesi_lelang;
    private long harga_terbentuk;
    private long biaya_aplikasi;
    private long nominal_pajak;
    private long total_bayar_bidder;
    private String waktu_transaksi;
    private String status_serah_terima;
    private String catatan_transaksi;
    private String nama_metode;

    public long getId() { return id; }
    public String getKodeTransaksi() { return kode_transaksi; }
    public long getIdSesiLelang() { return id_sesi_lelang; }
    public long getHargaTerbentuk() { return harga_terbentuk; }
    public long getBiayaAplikasi() { return biaya_aplikasi; }
    public long getNominalPajak() { return nominal_pajak; }
    public long getTotalBayarBidder() { return total_bayar_bidder; }
    public String getWaktuTransaksi() { return waktu_transaksi; }
    public String getStatusSerahTerima() { return status_serah_terima; }
    public String getCatatanTransaksi() { return catatan_transaksi; }
    public String getNamaMetode() { return nama_metode; }
}
