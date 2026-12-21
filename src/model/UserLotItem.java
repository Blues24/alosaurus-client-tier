package model;

public class UserLotItem {
    private long id_kurasi_lot;
    private long id_item;
    private String kode_item;
    private String nama_item;
    private long harga_dasar;
    private int stok;
    private String status_item;
    private String nama_seller;
    private String nama_kategori;
    private String nama_platform;
    private String nama_rarity;
    private int id_jalur_penjualan;
    private String nama_jalur;
    private String status_lot;
    private long id_sesi_lelang;
    private long kelipatan_bid;
    private long harga_saat_ini;
    private Integer id_pemenang_sementara;
    private String pemenang_sementara;
    private String status_sesi;
    private String waktu_selesai;

    public long getIdKurasiLot() { return id_kurasi_lot; }
    public long getIdItem() { return id_item; }
    public String getKodeItem() { return kode_item; }
    public String getNamaItem() { return nama_item; }
    public long getHargaDasar() { return harga_dasar; }
    public int getStok() { return stok; }
    public String getStatusItem() { return status_item; }
    public String getNamaSeller() { return nama_seller; }
    public String getNamaKategori() { return nama_kategori; }
    public String getNamaPlatform() { return nama_platform; }
    public String getNamaRarity() { return nama_rarity; }
    public int getIdJalurPenjualan() { return id_jalur_penjualan; }
    public String getNamaJalur() { return nama_jalur; }
    public String getStatusLot() { return status_lot; }
    public long getIdSesiLelang() { return id_sesi_lelang; }
    public long getKelipatanBid() { return kelipatan_bid > 0 ? kelipatan_bid : 50000; }
    public long getHargaSaatIni() { return harga_saat_ini > 0 ? harga_saat_ini : harga_dasar; }
    public Integer getIdPemenangSementara() { return id_pemenang_sementara; }
    public String getPemenangSementara() { return pemenang_sementara != null ? pemenang_sementara : "Belum ada"; }
    public String getStatusSesi() { return status_sesi; }
    public String getWaktuSelesai() { return waktu_selesai; }

    public boolean isLiveAuction() {
        return "Live Auction".equalsIgnoreCase(nama_jalur) || id_jalur_penjualan == 1;
    }
}
