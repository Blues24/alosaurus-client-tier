package model;

import com.google.gson.annotations.SerializedName;

public class RiwayatBid {
    @SerializedName(value = "id_riwayat_bid", alternate = { "id", "idRiwayatBid" })
    private int idRiwayatBid;

    @SerializedName(value = "id_sesi_lelang", alternate = { "id_lot", "idSesiLelang", "sesi_id" })
    private int idSesiLelang;

    @SerializedName(value = "id_bidder", alternate = { "idBidder", "bidder_id" })
    private int idBidder;

    @SerializedName(value = "nominal_bid", alternate = { "nominalBid", "nominal" })
    private long nominalBid;

    @SerializedName(value = "status_bid", alternate = { "statusBid", "status" })
    private String statusBid;

    @SerializedName(value = "waktu_bid", alternate = { "waktuBid", "created_at" })
    private String waktuBid;

    public RiwayatBid() {}

    public RiwayatBid(int idRiwayatBid, int idSesiLelang, int idBidder,
                      long nominalBid, String statusBid, String waktuBid) {
        this.idRiwayatBid = idRiwayatBid;
        this.idSesiLelang = idSesiLelang;
        this.idBidder = idBidder;
        this.nominalBid = nominalBid;
        this.statusBid = statusBid;
        this.waktuBid = waktuBid;
    }

    public int getIdRiwayatBid() { return idRiwayatBid; }
    public void setIdRiwayatBid(int idRiwayatBid) { this.idRiwayatBid = idRiwayatBid; }

    public int getIdSesiLelang() { return idSesiLelang; }
    public void setIdSesiLelang(int idSesiLelang) { this.idSesiLelang = idSesiLelang; }

    public int getIdBidder() { return idBidder; }
    public void setIdBidder(int idBidder) { this.idBidder = idBidder; }

    public long getNominalBid() { return nominalBid; }
    public void setNominalBid(long nominalBid) { this.nominalBid = nominalBid; }

    public String getStatusBid() { return statusBid; }
    public void setStatusBid(String statusBid) { this.statusBid = statusBid; }

    public String getWaktuBid() { return waktuBid; }
    public void setWaktuBid(String waktuBid) { this.waktuBid = waktuBid; }
}