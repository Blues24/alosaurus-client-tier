package model;

import com.google.gson.annotations.SerializedName;

public class MutasiEscrow {
    @SerializedName(value = "id_mutasi", alternate = { "id", "idMutasi" })
    private int idMutasi;

    @SerializedName(value = "id_bidder", alternate = { "idBidder", "bidder_id" })
    private int idBidder;

    @SerializedName(value = "jenis_mutasi", alternate = { "jenisMutasi", "jenis" })
    private String jenisMutasi;

    @SerializedName("nominal")
    private long nominal;

    @SerializedName(value = "saldo_akhir", alternate = { "saldoAkhir" })
    private long saldoAkhir;

    @SerializedName("keterangan")
    private String keterangan;

    @SerializedName(value = "waktu_mutasi", alternate = { "waktuMutasi", "created_at" })
    private String waktuMutasi;

    public MutasiEscrow() {}

    public MutasiEscrow(int idMutasi, int idBidder, String jenisMutasi, long nominal,
                        long saldoAkhir, String keterangan, String waktuMutasi) {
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

    public long getNominal() { return nominal; }
    public void setNominal(long nominal) { this.nominal = nominal; }

    public long getSaldoAkhir() { return saldoAkhir; }
    public void setSaldoAkhir(long saldoAkhir) { this.saldoAkhir = saldoAkhir; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getWaktuMutasi() { return waktuMutasi; }
    public void setWaktuMutasi(String waktuMutasi) { this.waktuMutasi = waktuMutasi; }
}