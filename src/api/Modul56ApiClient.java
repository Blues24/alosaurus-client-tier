package api;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.KlaimFlashSale;
import model.LogReport;
import model.MutasiEscrow;
import model.NotifikasiLive;
import model.PengaturanSistem;
import model.RiwayatBid;

public class Modul56ApiClient extends ApiClient {
    private final String customBaseUrl;

    public Modul56ApiClient() {
        this.customBaseUrl = null;
    }

    public Modul56ApiClient(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            this.customBaseUrl = null;
        } else {
            this.customBaseUrl = baseUrl.endsWith("/")
                    ? baseUrl.substring(0, baseUrl.length() - 1)
                    : baseUrl;
        }
    }

    public String getBaseUrl() {
        return customBaseUrl != null ? customBaseUrl : BASE_URL;
    }

    private HttpRequest.Builder buildRequest(String path) {
        if (customBaseUrl == null) {
            return requestBuilder(path);
        }
        return HttpRequest.newBuilder()
                .uri(URI.create(customBaseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json");
    }

    private String limitQuery(int limit) {
        if (limit <= 0) {
            return "";
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("limit", String.valueOf(limit));
        return buildQueryString(params);
    }

    private <T> List<T> getList(String path, Type responseType) throws Exception {
        HttpRequest req = buildRequest(path).GET().build();
        List<T> list = sendAndParse(req, responseType);
        return list != null ? list : Collections.emptyList();
    }

    private <T> T post(String path, Object payload, Type responseType) throws Exception {
        String json = gson.toJson(payload);
        HttpRequest req = buildRequest(path)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, responseType);
    }

    private <T> T put(String path, Object payload, Type responseType) throws Exception {
        String json = gson.toJson(payload);
        HttpRequest req = buildRequest(path)
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, responseType);
    }

    // === MODUL 5: Riwayat Bid ===
    public List<RiwayatBid> getRiwayatBid(int limit) throws Exception {
        Type type = new TypeToken<ApiResponse<List<RiwayatBid>>>() {}.getType();
        return getList("/riwayat-bid" + limitQuery(limit), type);
    }

    public RiwayatBid createRiwayatBid(RiwayatBid bid) throws Exception {
        Type type = new TypeToken<ApiResponse<RiwayatBid>>() {}.getType();
        return post("/riwayat-bid", bid, type);
    }

    // === MODUL 5: Klaim Flash Sale ===
    public List<KlaimFlashSale> getKlaimFlashSale(int limit) throws Exception {
        Type type = new TypeToken<ApiResponse<List<KlaimFlashSale>>>() {}.getType();
        return getList("/klaim-flash-sale" + limitQuery(limit), type);
    }

    public KlaimFlashSale createKlaimFlashSale(KlaimFlashSale klaim) throws Exception {
        Type type = new TypeToken<ApiResponse<KlaimFlashSale>>() {}.getType();
        return post("/klaim-flash-sale", klaim, type);
    }

    // === MODUL 5: Notifikasi Live ===
    public List<NotifikasiLive> getNotifikasiLive(int limit) throws Exception {
        Type type = new TypeToken<ApiResponse<List<NotifikasiLive>>>() {}.getType();
        return getList("/notifikasi-live" + limitQuery(limit), type);
    }

    public NotifikasiLive createNotifikasiLive(NotifikasiLive notif) throws Exception {
        Type type = new TypeToken<ApiResponse<NotifikasiLive>>() {}.getType();
        return post("/notifikasi-live", notif, type);
    }

    // === MODUL 5: Mutasi Escrow ===
    public List<MutasiEscrow> getMutasiEscrow(int limit) throws Exception {
        Type type = new TypeToken<ApiResponse<List<MutasiEscrow>>>() {}.getType();
        return getList("/mutasi-escrow" + limitQuery(limit), type);
    }

    public MutasiEscrow createMutasiEscrow(MutasiEscrow mutasi) throws Exception {
        Type type = new TypeToken<ApiResponse<MutasiEscrow>>() {}.getType();
        return post("/mutasi-escrow", mutasi, type);
    }

    // === MODUL 6: Pengaturan Sistem ===
    public List<PengaturanSistem> getPengaturanSistem() throws Exception {
        Type type = new TypeToken<ApiResponse<List<PengaturanSistem>>>() {}.getType();
        return getList("/pengaturan-sistem", type);
    }

    public PengaturanSistem updatePengaturanSistem(PengaturanSistem setting) throws Exception {
        Type type = new TypeToken<ApiResponse<PengaturanSistem>>() {}.getType();
        return put("/pengaturan-sistem/" + setting.getIdPengaturan(), setting, type);
    }

    // === MODUL 6: Log Report ===
    public List<LogReport> getLogReport(int limit) throws Exception {
        Type type = new TypeToken<ApiResponse<List<LogReport>>>() {}.getType();
        return getList("/log-report" + limitQuery(limit), type);
    }

    public LogReport createLogReport(LogReport log) throws Exception {
        Type type = new TypeToken<ApiResponse<LogReport>>() {}.getType();
        return post("/log-report", log, type);
    }

    public void deleteLogReport(int id) throws Exception {
        HttpRequest req = buildRequest("/log-report/" + id).DELETE().build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }
}