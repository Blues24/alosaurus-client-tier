package model;

import com.google.gson.annotations.SerializedName;

/**
 * Model akun Bidder (dipakai bersama oleh User Portal lama dan Modul 3–4).
 * Catatan kompatibilitas: {@code id_bidder} dipertahankan bertipe {@code int}
 * agar tetap kompatibel dengan UserApiClient/UserController (kapasitas maks. {@link Integer#MAX_VALUE}).
 */
public class Bidder {
    @SerializedName(value = "id_bidder", alternate = { "id", "bidder_id", "bidderId" })
    private int id_bidder;
    @SerializedName(value = "nama_bidder", alternate = { "nama", "name" })
    private String nama_bidder;
    private String email;
    @SerializedName(value = "saldo_tersedia", alternate = { "saldoTersedia" })
    private long saldo_tersedia;
    @SerializedName(value = "saldo_tertahan", alternate = { "saldoTertahan" })
    private long saldo_tertahan;
    @SerializedName(value = "status_akun", alternate = { "statusAkun", "status" })
    private String status_akun;
    @SerializedName(value = "role", alternate = { "peran" })
    private String role;

    public Bidder() {}

    public Bidder(int idBidder, String namaBidder, String email, long saldoTersedia,
                  long saldoTertahan, String statusAkun, String role) {
        this.id_bidder = idBidder;
        this.nama_bidder = namaBidder;
        this.email = email;
        this.saldo_tersedia = saldoTersedia;
        this.saldo_tertahan = saldoTertahan;
        this.status_akun = statusAkun;
        this.role = role;
    }

    public int getIdBidder() { return id_bidder; }
    public long getId() { return id_bidder; }
    public String getNamaBidder() { return nama_bidder; }
    public String getEmail() { return email; }
    public long getSaldoTersedia() { return saldo_tersedia; }
    public long getSaldoTertahan() { return saldo_tertahan; }
    public String getStatusAkun() { return status_akun; }
    public String getRole() {
        return (role == null || role.isBlank()) ? "bidder" : role;
    }

    public boolean isOperatorOrAdmin() {
        String r = getRole().trim().toLowerCase();
        return "operator".equals(r) || "admin".equals(r);
    }

    public void setIdBidder(int idBidder) { this.id_bidder = idBidder; }
    public void setNamaBidder(String namaBidder) { this.nama_bidder = namaBidder; }
    public void setEmail(String email) { this.email = email; }
    public void setSaldoTersedia(long saldoTersedia) { this.saldo_tersedia = saldoTersedia; }
    public void setSaldoTertahan(long saldoTertahan) { this.saldo_tertahan = saldoTertahan; }
    public void setStatusAkun(String statusAkun) { this.status_akun = statusAkun; }
    public void setRole(String role) { this.role = role; }

    @Override
    public String toString() {
        return (nama_bidder != null ? nama_bidder : "Bidder") + " (#" + id_bidder + ")";
    }
}
