package model;

import com.google.gson.annotations.SerializedName;

public class KlaimFlashSale {
    @SerializedName("id_klaim")
    private int idKlaim;

    @SerializedName("id_item")
    private int idItem;

    @SerializedName("id_bidder")
    private int idBidder;

    @SerializedName("jumlah_klaim")
    private int jumlahKlaim;

    @SerializedName("harga_klaim")
    private double hargaKlaim;

    @SerializedName("status_klaim")
    private String statusKlaim;

    @SerializedName("waktu_klaim")
    private String waktuKlaim;

    public KlaimFlashSale() {}

    public KlaimFlashSale(int idKlaim, int idItem, int idBidder, int jumlahKlaim,
                          double hargaKlaim, String statusKlaim, String waktuKlaim) {
        this.idKlaim = idKlaim;
        this.idItem = idItem;
        this.idBidder = idBidder;
        this.jumlahKlaim = jumlahKlaim;
        this.hargaKlaim = hargaKlaim;
        this.statusKlaim = statusKlaim;
        this.waktuKlaim = waktuKlaim;
    }

    public int getIdKlaim() { return idKlaim; }
    public void setIdKlaim(int idKlaim) { this.idKlaim = idKlaim; }

    public int getIdItem() { return idItem; }
    public void setIdItem(int idItem) { this.idItem = idItem; }

    public int getIdBidder() { return idBidder; }
    public void setIdBidder(int idBidder) { this.idBidder = idBidder; }

    public int getJumlahKlaim() { return jumlahKlaim; }
    public void setJumlahKlaim(int jumlahKlaim) { this.jumlahKlaim = jumlahKlaim; }

    public double getHargaKlaim() { return hargaKlaim; }
    public void setHargaKlaim(double hargaKlaim) { this.hargaKlaim = hargaKlaim; }

    public String getStatusKlaim() { return statusKlaim; }
    public void setStatusKlaim(String statusKlaim) { this.statusKlaim = statusKlaim; }

    public String getWaktuKlaim() { return waktuKlaim; }
    public void setWaktuKlaim(String waktuKlaim) { this.waktuKlaim = waktuKlaim; }
}