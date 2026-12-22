package model;

import com.google.gson.annotations.SerializedName;

public class KlaimFlashSale {
    @SerializedName(value = "id_klaim", alternate = { "id", "idKlaim" })
    private int idKlaim;

    @SerializedName(value = "id_item", alternate = { "idItem", "item_id" })
    private int idItem;

    @SerializedName(value = "id_bidder", alternate = { "idBidder", "bidder_id" })
    private int idBidder;

    @SerializedName(value = "jumlah_klaim", alternate = { "jumlahKlaim", "qty", "jumlah" })
    private int jumlahKlaim;

    @SerializedName(value = "harga_klaim", alternate = { "hargaKlaim", "total_bayar", "nominal" })
    private long hargaKlaim;

    @SerializedName(value = "status_klaim", alternate = { "statusKlaim", "status" })
    private String statusKlaim;

    @SerializedName(value = "waktu_klaim", alternate = { "waktuKlaim", "created_at" })
    private String waktuKlaim;

    public KlaimFlashSale() {}

    public KlaimFlashSale(int idKlaim, int idItem, int idBidder, int jumlahKlaim,
                          long hargaKlaim, String statusKlaim, String waktuKlaim) {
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

    public long getHargaKlaim() { return hargaKlaim; }
    public void setHargaKlaim(long hargaKlaim) { this.hargaKlaim = hargaKlaim; }

    public String getStatusKlaim() { return statusKlaim; }
    public void setStatusKlaim(String statusKlaim) { this.statusKlaim = statusKlaim; }

    public String getWaktuKlaim() { return waktuKlaim; }
    public void setWaktuKlaim(String waktuKlaim) { this.waktuKlaim = waktuKlaim; }
}