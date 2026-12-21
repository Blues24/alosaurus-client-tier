package model;

public class Item {
    private long id_item;
    private String kode_item;
    private int id_seller;
    private int id_kategori;
    private int id_platform;
    private int id_rarity;
    private String nama_item;
    private double harga_dasar;
    private int stok;
    private String status;

    private String nama_seller;
    private String nama_kategori;
    private String nama_platform;
    private String nama_rarity;

    public long getIdItem() { return id_item; }
    public void setIdItem(long id_item) { this.id_item = id_item; }

    public String getKodeItem() { return kode_item; }
    public void setKodeItem(String kode_item) { this.kode_item = kode_item; }

    public int getIdSeller() { return id_seller; }
    public void setIdSeller(int id_seller) { this.id_seller = id_seller; }

    public int getIdKategori() { return id_kategori; }
    public void setIdKategori(int id_kategori) { this.id_kategori = id_kategori; }

    public int getIdPlatform() { return id_platform; }
    public void setIdPlatform(int id_platform) { this.id_platform = id_platform; }

    public int getIdRarity() { return id_rarity; }
    public void setIdRarity(int id_rarity) { this.id_rarity = id_rarity; }

    public String getNamaItem() { return nama_item; }
    public void setNamaItem(String nama_item) { this.nama_item = nama_item; }

    public double getHargaDasar() { return harga_dasar; }
    public void setHargaDasar(double harga_dasar) { this.harga_dasar = harga_dasar; }

    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNamaSeller() { return nama_seller; }
    public String getNamaKategori() { return nama_kategori; }
    public String getNamaPlatform() { return nama_platform; }
    public String getNamaRarity() { return nama_rarity; }

    @Override
    public String toString() {
        return (kode_item != null ? kode_item : "") + " - " + (nama_item != null ? nama_item : "");
    }
}
