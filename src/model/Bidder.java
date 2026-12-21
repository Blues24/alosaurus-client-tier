package model;

public class Bidder {
    private int id_bidder;
    private String nama_bidder;
    private String email;
    private long saldo_tersedia;
    private long saldo_tertahan;
    private String status_akun;

    public int getIdBidder() { return id_bidder; }
    public String getNamaBidder() { return nama_bidder; }
    public String getEmail() { return email; }
    public long getSaldoTersedia() { return saldo_tersedia; }
    public long getSaldoTertahan() { return saldo_tertahan; }
    public String getStatusAkun() { return status_akun; }

    @Override
    public String toString() {
        return nama_bidder + " (#" + id_bidder + ")";
    }
}
