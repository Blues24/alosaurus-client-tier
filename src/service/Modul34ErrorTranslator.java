package service;

import java.net.ConnectException;

import config.Modul34Config;

/**
 * Penerjemah tunggal kode status HTTP dan kegagalan jaringan menjadi judul & pesan
 * Bahasa Indonesia yang konsisten untuk seluruh dialog UI Modul 3 & Modul 4.
 */
public final class Modul34ErrorTranslator {
    private Modul34ErrorTranslator() {}

    public static String dialogTitleForStatus(int statusCode) {
        return switch (statusCode) {
            case 400 -> "Input Tidak Valid (400)";
            case 401 -> "Sesi Berakhir (401)";
            case 402 -> "Saldo Tidak Cukup (402)";
            case 403 -> "Akses Ditolak (403)";
            case 404 -> "Data Tidak Ditemukan (404)";
            case 409 -> "Konflik Status Sesi (409)";
            case 413 -> "Payload Terlalu Besar (413)";
            case 422 -> "Nominal Tidak Valid (422)";
            case 500 -> "Error Server (500)";
            default -> "Kesalahan API (" + statusCode + ")";
        };
    }

    public static String messageForStatus(int statusCode, String serverDetail) {
        String summary = switch (statusCode) {
            case 400 -> "Input yang dikirim tidak valid. Periksa kembali kolom formulir Anda.";
            case 401 -> "Sesi login telah berakhir atau token tidak valid. Silakan login ulang.";
            case 402 -> "Saldo tersedia bidder tidak mencukupi untuk memproses operasi ini.";
            case 403 -> "Akses ditolak. Pastikan akun aktif, memiliki izin yang sesuai, dan bukan seller lot sendiri.";
            case 404 -> "Data yang diminta tidak ditemukan di server.";
            case 409 -> "Sesi lelang sudah tidak aktif atau sudah pernah difinalisasi.";
            case 413 -> "Ukuran data yang dikirim melebihi batas maksimum server (1 MB).";
            case 422 -> "Nominal yang dimasukkan tidak valid atau tidak memenuhi ketentuan minimum.";
            case 500 -> "Terjadi kesalahan internal pada server backend.";
            default -> "Permintaan ke server gagal dengan kode HTTP " + statusCode + ".";
        };
        if (serverDetail != null && !serverDetail.isBlank()) {
            return summary + "\nDetail server: " + serverDetail;
        }
        return summary;
    }

    public static boolean isConnectionFailure(Throwable error) {
        Throwable cursor = error;
        int depth = 0;
        while (cursor != null && depth < 12) {
            if (cursor instanceof ConnectException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null && (msg.contains("Connection refused") || msg.contains("ConnectException"))) {
                return true;
            }
            cursor = cursor.getCause();
            depth++;
        }
        return false;
    }

    public static String connectionFailureMessage() {
        return "Tidak dapat terhubung ke backend Go (" + Modul34Config.API_BASE_URL + ").\n"
                + "Pastikan server alosaurus-backend-go sedang berjalan.";
    }
}
