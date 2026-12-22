package model;

import com.google.gson.annotations.SerializedName;

public class PengaturanSistem {
    @SerializedName(value = "id_pengaturan", alternate = { "id", "idPengaturan" })
    private int idPengaturan;

    @SerializedName(value = "kunci", alternate = { "key" })
    private String kunci;

    @SerializedName(value = "nilai", alternate = { "value" })
    private String nilai;

    @SerializedName(value = "keterangan", alternate = { "deskripsi" })
    private String keterangan;

    @SerializedName(value = "diperbarui_pada", alternate = { "diperbaruiPada", "updated_at" })
    private String diperbaruiPada;

    public PengaturanSistem() {}

    public PengaturanSistem(int idPengaturan, String kunci, String nilai,
                            String keterangan, String diperbaruiPada) {
        this.idPengaturan = idPengaturan;
        this.kunci = kunci;
        this.nilai = nilai;
        this.keterangan = keterangan;
        this.diperbaruiPada = diperbaruiPada;
    }

    public int getIdPengaturan() { return idPengaturan; }
    public void setIdPengaturan(int idPengaturan) { this.idPengaturan = idPengaturan; }

    public String getKunci() { return kunci; }
    public void setKunci(String kunci) { this.kunci = kunci; }

    public String getNilai() { return nilai; }
    public void setNilai(String nilai) { this.nilai = nilai; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getDiperbaruiPada() { return diperbaruiPada; }
    public void setDiperbaruiPada(String diperbaruiPada) { this.diperbaruiPada = diperbaruiPada; }
}