package model;

public class BidEntry {
    private long id;
    private long id_lot;
    private int id_bidder;
    private String nama_bidder;
    private long nominal_bid;
    private String waktu_bid;
    private String status_bid;

    public long getId() { return id; }
    public long getIdLot() { return id_lot; }
    public int getIdBidder() { return id_bidder; }
    public String getNamaBidder() { return nama_bidder; }
    public long getNominalBid() { return nominal_bid; }
    public String getWaktuBid() { return waktu_bid; }
    public String getStatusBid() { return status_bid; }
}
