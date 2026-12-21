package model;

public class KurasiLot {
    private long id_kurasi_lot;
    private int id_seller;
    private long id_item;
    private int id_jalur_penjualan;
    private String status_kurasi;
    private String status_lot;
    private String catatan_kurator;

    private String nama_seller;
    private String kode_item;
    private String nama_item;
    private double harga_dasar;
    private int stok;
    private String status_item;
    private String nama_jalur;

    public long getIdKurasiLot() { return id_kurasi_lot; }
    public void setIdKurasiLot(long id_kurasi_lot) { this.id_kurasi_lot = id_kurasi_lot; }

    public int getIdSeller() { return id_seller; }
    public void setIdSeller(int id_seller) { this.id_seller = id_seller; }

    public long getIdItem() { return id_item; }
    public void setIdItem(long id_item) { this.id_item = id_item; }

    public int getIdJalurPenjualan() { return id_jalur_penjualan; }
    public void setIdJalurPenjualan(int id_jalur_penjualan) { this.id_jalur_penjualan = id_jalur_penjualan; }

    public String getStatusKurasi() { return status_kurasi; }
    public void setStatusKurasi(String status_kurasi) { this.status_kurasi = status_kurasi; }

    public String getStatusLot() { return status_lot; }
    public void setStatusLot(String status_lot) { this.status_lot = status_lot; }

    public String getCatatanKurator() { return catatan_kurator; }
    public void setCatatanKurator(String catatan_kurator) { this.catatan_kurator = catatan_kurator; }

    public String getNamaSeller() { return nama_seller; }
    public String getKodeItem() { return kode_item; }
    public String getNamaItem() { return nama_item; }
    public double getHargaDasar() { return harga_dasar; }
    public int getStok() { return stok; }
    public String getStatusItem() { return status_item; }
    public String getNamaJalur() { return nama_jalur; }
}
