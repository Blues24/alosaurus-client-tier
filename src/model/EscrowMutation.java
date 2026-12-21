package model;

public class EscrowMutation {
    private long id;
    private int id_bidder;
    private String jenis_mutasi;
    private long nominal;
    private String keterangan;
    private String waktu_mutasi;

    public long getId() { return id; }
    public int getIdBidder() { return id_bidder; }
    public String getJenisMutasi() { return jenis_mutasi; }
    public long getNominal() { return nominal; }
    public String getKeterangan() { return keterangan; }
    public String getWaktuMutasi() { return waktu_mutasi; }
}
