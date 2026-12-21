package model;

public class Seller {
    private int id_seller;
    private String nama_seller;
    private String kontak;
    private String status_verifikasi;
    private double rating;

    public int getIdSeller() { return id_seller; }
    public void setIdSeller(int id_seller) { this.id_seller = id_seller; }

    public String getNamaSeller() { return nama_seller; }
    public void setNamaSeller(String nama_seller) { this.nama_seller = nama_seller; }

    public String getKontak() { return kontak; }
    public void setKontak(String kontak) { this.kontak = kontak; }

    public String getStatusVerifikasi() { return status_verifikasi; }
    public void setStatusVerifikasi(String status_verifikasi) { this.status_verifikasi = status_verifikasi; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    @Override
    public String toString() {
        return nama_seller != null ? nama_seller + " (#" + id_seller + ")" : "";
    }
}
