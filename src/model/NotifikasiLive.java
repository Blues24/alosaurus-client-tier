package model;

import com.google.gson.annotations.SerializedName;

public class NotifikasiLive {
    @SerializedName("id_notifikasi")
    private int idNotifikasi;

    @SerializedName("jenis_event")
    private String jenisEvent;

    @SerializedName("pesan")
    private String pesan;

    @SerializedName("target_bidder")
    private Integer targetBidder;

    @SerializedName("status_baca")
    private String statusBaca;

    @SerializedName("waktu_kirim")
    private String waktuKirim;

    public NotifikasiLive() {}

    public NotifikasiLive(int idNotifikasi, String jenisEvent, String pesan,
                          Integer targetBidder, String statusBaca, String waktuKirim) {
        this.idNotifikasi = idNotifikasi;
        this.jenisEvent = jenisEvent;
        this.pesan = pesan;
        this.targetBidder = targetBidder;
        this.statusBaca = statusBaca;
        this.waktuKirim = waktuKirim;
    }

    public int getIdNotifikasi() { return idNotifikasi; }
    public void setIdNotifikasi(int idNotifikasi) { this.idNotifikasi = idNotifikasi; }

    public String getJenisEvent() { return jenisEvent; }
    public void setJenisEvent(String jenisEvent) { this.jenisEvent = jenisEvent; }

    public String getPesan() { return pesan; }
    public void setPesan(String pesan) { this.pesan = pesan; }

    public Integer getTargetBidder() { return targetBidder; }
    public void setTargetBidder(Integer targetBidder) { this.targetBidder = targetBidder; }

    public String getStatusBaca() { return statusBaca; }
    public void setStatusBaca(String statusBaca) { this.statusBaca = statusBaca; }

    public String getWaktuKirim() { return waktuKirim; }
    public void setWaktuKirim(String waktuKirim) { this.waktuKirim = waktuKirim; }
}