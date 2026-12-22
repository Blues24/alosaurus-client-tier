package model;

import com.google.gson.annotations.SerializedName;

public class RiwayatBid {
    @SerializedName("id_riwayat_bid")
    private int idRiwayatBid;

    @SerializedName("id_sesi_lelang")
    private int idSesiLelang;

    @SerializedName("id_bidder")
    private int idBidder;

    @SerializedName("nominal_bid")
    private double nominalBid;

    @SerializedName("status_bid")
    private String statusBid;

    @SerializedName("waktu_bid")
    private String waktuBid;

    public RiwayatBid() {}

    public RiwayatBid(int idRiwayatBid, int idSesiLelang, int idBidder,
                      double nominalBid, String statusBid, String waktuBid) {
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

    public double getNominalBid() { return nominalBid; }
    public void setNominalBid(double nominalBid) { this.nominalBid = nominalBid; }

    public String getStatusBid() { return statusBid; }
    public void setStatusBid(String statusBid) { this.statusBid = statusBid; }

    public String getWaktuBid() { return waktuBid; }
    public void setWaktuBid(String waktuBid) { this.waktuBid = waktuBid; }
}