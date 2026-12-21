package model;

public class JalurPenjualan {
    private int id_jalur_penjualan;
    private String nama_jalur;

    public JalurPenjualan() {
    }

    public JalurPenjualan(int id_jalur_penjualan, String nama_jalur) {
        this.id_jalur_penjualan = id_jalur_penjualan;
        this.nama_jalur = nama_jalur;
    }

    public int getIdJalurPenjualan() { return id_jalur_penjualan; }
    public void setIdJalurPenjualan(int id_jalur_penjualan) { this.id_jalur_penjualan = id_jalur_penjualan; }

    public String getNamaJalur() { return nama_jalur; }
    public void setNamaJalur(String nama_jalur) { this.nama_jalur = nama_jalur; }

    @Override
    public String toString() {
        return nama_jalur != null ? nama_jalur : "";
    }
}
