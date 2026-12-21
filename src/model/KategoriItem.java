package model;

public class KategoriItem {
    private int id_kategori;
    private String nama_kategori;

    public KategoriItem() {
    }

    public KategoriItem(int id_kategori, String nama_kategori) {
        this.id_kategori = id_kategori;
        this.nama_kategori = nama_kategori;
    }

    public int getIdKategori() { return id_kategori; }
    public void setIdKategori(int id_kategori) { this.id_kategori = id_kategori; }

    public String getNamaKategori() { return nama_kategori; }
    public void setNamaKategori(String nama_kategori) { this.nama_kategori = nama_kategori; }

    @Override
    public String toString() {
        return nama_kategori != null ? nama_kategori : "";
    }
}
