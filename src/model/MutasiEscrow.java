package model;

import com.google.gson.annotations.SerializedName;

public class MutasiEscrow {
    @SerializedName("id_mutasi")
    private int idMutasi;

    @SerializedName("id_bidder")
    private int idBidder;

    @SerializedName("jenis_mutasi")
    private String jenisMutasi;

    @SerializedName("nominal")
    private double nominal;

    @SerializedName("saldo_akhir")
    private double saldoAkhir;

    @SerializedName("keterangan")
    private String keterangan;

    @SerializedName("waktu_mutasi")
    private String waktuMutasi;

    public MutasiEscrow() {}

    public MutasiEscrow(int idMutasi, int idBidder, String jenisMutasi, double nominal,
                        double saldoAkhir, String keterangan, String waktuMutasi) {
        this.idMutasi = idMutasi;
        this.idBidder = idBidder;
        this.jenisMutasi = jenisMutasi;
        this.nominal = nominal;
        this.saldoAkhir = saldoAkhir;
        this.keterangan = keterangan;
        this.waktuMutasi = waktuMutasi;
    }

    public int getIdMutasi() { return idMutasi; }
    public void setIdMutasi(int idMutasi) { this.idMutasi = idMutasi; }

    public int getIdBidder() { return idBidder; }
    public void setIdBidder(int idBidder) { this.idBidder = idBidder; }

    public String getJenisMutasi() { return jenisMutasi; }
    public void setJenisMutasi(String jenisMutasi) { this.jenisMutasi = jenisMutasi; }

    public double getNominal() { return nominal; }
    public void setNominal(double nominal) { this.nominal = nominal; }

    public double getSaldoAkhir() { return saldoAkhir; }
    public void setSaldoAkhir(double saldoAkhir) { this.saldoAkhir = saldoAkhir; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getWaktuMutasi() { return waktuMutasi; }
    public void setWaktuMutasi(String waktuMutasi) { this.waktuMutasi = waktuMutasi; }
}