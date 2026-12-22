package api;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import config.Modul34Config;
import model.Bidder;
import model.JenisPajak;
import model.MetodePembayaran;
import model.SesiDetail;
import model.SesiLelang;
import model.TransaksiEscrow;
import util.GsonFactory;

/**
 * Async HTTP client berbasis java.net.http.HttpClient untuk Go REST API (:8081)
 * khusus Modul 3 (Bidder & Sesi Lelang) dan Modul 4 (Pajak, Pembayaran & Escrow).
 */
public class Modul34ApiClient {
    private final String baseUrl;
    private final HttpClient httpClient;
    private final Gson gson = GsonFactory.get();

    private volatile String bearerToken;
    private volatile Bidder activeBidder;

    public Modul34ApiClient() {
        this(Modul34Config.API_BASE_URL);
    }

    public Modul34ApiClient(String baseUrl) {
        String normalized = (baseUrl != null ? baseUrl.trim() : Modul34Config.API_BASE_URL);
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        URI parsed = URI.create(normalized);
        if (parsed.getScheme() == null || parsed.getHost() == null) {
            throw new IllegalArgumentException("API base URL tidak valid: " + normalized);
        }
        this.baseUrl = normalized;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Modul34Config.HTTP_CONNECT_TIMEOUT_SECONDS))
                .build();
    }

    public String getBaseUrl() { return baseUrl; }
    public String getBearerToken() { return bearerToken; }
    public Bidder getActiveBidder() { return activeBidder; }
    public boolean isAuthenticated() { return bearerToken != null && !bearerToken.isBlank(); }

    public void setSession(String token, Bidder bidder) {
        this.bearerToken = token;
        this.activeBidder = bidder;
    }

    public void clearSession() {
        this.bearerToken = null;
        this.activeBidder = null;
    }

    // -------------------------------------------------------------------------
    // Auth & Live Endpoints (Go Backend :8081)
    // -------------------------------------------------------------------------

    public static class LoginResult {
        public String token;
        public Bidder bidder;
    }

    public CompletableFuture<LoginResult> loginAsync(long bidderId, String email, String password) {
        if (bidderId <= 0 || bidderId > Integer.MAX_VALUE) {
            return CompletableFuture.failedFuture(
                    new ApiException(400, "bidderId harus berada di antara 1 dan " + Integer.MAX_VALUE));
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("bidderId", bidderId);
        payload.put("email", email != null ? email.trim() : "");
        payload.put("password", password != null ? password : "");

        HttpRequest req = requestBuilder("/api/v1/auth/login", false)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload)))
                .build();

        return sendRawAsync(req).thenApply(resp -> {
            JsonElement data = unwrapDataElement(resp.statusCode, resp.body);
            LoginResult res = new LoginResult();
            if (data != null && data.isJsonObject()) {
                JsonObject obj = data.getAsJsonObject();
                res.token = getString(obj, "token", "access_token", "accessToken", "jwt");
                if (obj.has("bidder") && obj.get("bidder").isJsonObject()) {
                    res.bidder = gson.fromJson(obj.get("bidder"), Bidder.class);
                } else if (obj.has("user") && obj.get("user").isJsonObject()) {
                    res.bidder = gson.fromJson(obj.get("user"), Bidder.class);
                }
            }
            // Tidak memutasi this.bearerToken/activeBidder di background thread;
            // commit sesi dilakukan atomik melalui setSession(...) di EDT setelah profil lengkap valid.
            return res;
        });
    }

    public CompletableFuture<Bidder> getBidderMeAsync() {
        return getBidderMeWithTokenAsync(this.bearerToken);
    }

    public CompletableFuture<Bidder> getBidderMeWithTokenAsync(String explicitToken) {
        HttpRequest req = requestBuilder("/api/v1/bidder/me", explicitToken).GET().build();
        return sendRawAsync(req).thenApply(resp -> {
            Bidder bidder = parseObject(resp.statusCode, resp.body, Bidder.class);
            return bidder;
        });
    }

    public CompletableFuture<List<SesiLelang>> getActiveAuctionsAsync() {
        HttpRequest req = requestBuilder("/api/v1/auctions", true).GET().build();
        Type listType = new TypeToken<List<SesiLelang>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parseList(resp.statusCode, resp.body, listType));
    }

    /**
     * Memanggil GET /api/v1/auctions/{id}.
     * CRITICAL QUIRK: Backend Go menghilangkan field "id" akibat struct embedding collision,
     * sehingga sesiId WAJIB dipertahankan secara manual dari parameter URL.
     */
    public CompletableFuture<SesiDetail> getAuctionDetailAsync(long sesiId) {
        HttpRequest req = requestBuilder("/api/v1/auctions/" + sesiId, true).GET().build();
        return sendRawAsync(req).thenApply(resp -> {
            SesiDetail detail = parseObject(resp.statusCode, resp.body, SesiDetail.class);
            if (detail == null) {
                detail = new SesiDetail();
            }
            detail.setSesiId(sesiId);
            return detail;
        });
    }

    /** Operator/Admin only — idempotent settlement menjadi transaksi_escrow. */
    public CompletableFuture<TransaksiEscrow> settleAuctionAsync(long sesiId, Long idMetodePembayaran,
                                                                 Long idJenisPajak, String catatan) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (idMetodePembayaran != null && idMetodePembayaran > 0) {
            body.put("id_metode_pembayaran", idMetodePembayaran);
        }
        if (idJenisPajak != null && idJenisPajak > 0) {
            body.put("id_jenis_pajak", idJenisPajak);
        }
        if (catatan != null && !catatan.isBlank()) {
            body.put("catatan_transaksi", catatan.trim());
        }
        HttpRequest req = requestBuilder("/api/v1/auctions/" + sesiId + "/settle", true)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        return sendRawAsync(req).thenApply(resp -> {
            TransaksiEscrow tx = parseObject(resp.statusCode, resp.body, TransaksiEscrow.class);
            if (tx != null && tx.getIdSesiLelang() == 0) {
                tx.setIdSesiLelang(sesiId);
            }
            return tx;
        });
    }

    /** Operator/Admin only — mengambil satu record transaksi_escrow berdasarkan ID. */
    public CompletableFuture<TransaksiEscrow> getEscrowByIdAsync(long escrowId) {
        HttpRequest req = requestBuilder("/api/v1/escrow/" + escrowId, true).GET().build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, TransaksiEscrow.class));
    }

    // -------------------------------------------------------------------------
    // Paginated CRUD Readiness Hooks (handler_modul34.go)
    // Never load 500k bidder / 50k sesi / 500k escrow rows at once.
    // -------------------------------------------------------------------------

    public static class PagedList<T> {
        public final List<T> items;
        public final int page;
        public final int limit;
        public final long totalRecords;
        public final int totalPages;

        public PagedList(List<T> items, int page, int limit, long totalRecords, int totalPages) {
            this.items = items != null ? items : new ArrayList<>();
            this.page = Math.max(1, page);
            this.limit = Math.max(1, limit);
            this.totalRecords = Math.max(0, totalRecords);
            this.totalPages = Math.max(1, totalPages);
        }
    }

    // --- Bidder (500k rows) ---
    public CompletableFuture<PagedList<Bidder>> listBiddersAsync(int page, int limit, String search,
                                                                 String statusAkun, String role) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(page));
        params.put("limit", String.valueOf(limit));
        putIfPresent(params, "search", search);
        putIfNotAll(params, "status", statusAkun);
        putIfNotAll(params, "role", role);
        HttpRequest req = requestBuilder("/api/v1/bidders" + buildQuery(params), true).GET().build();
        Type listType = new TypeToken<List<Bidder>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parsePaged(resp.statusCode, resp.body, listType, page, limit));
    }

    public CompletableFuture<Bidder> createBidderAsync(Bidder bidder, String password) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nama_bidder", bidder.getNamaBidder());
        payload.put("email", bidder.getEmail());
        payload.put("saldo_tersedia", bidder.getSaldoTersedia());
        payload.put("saldo_tertahan", bidder.getSaldoTertahan());
        payload.put("status_akun", bidder.getStatusAkun());
        payload.put("role", bidder.getRole());
        if (password != null && !password.isBlank()) {
            payload.put("password", password);
        }
        HttpRequest req = requestBuilder("/api/v1/bidders", true)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, Bidder.class));
    }

    public CompletableFuture<Bidder> updateBidderAsync(Bidder bidder) {
        HttpRequest req = requestBuilder("/api/v1/bidders/" + bidder.getIdBidder(), true)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(bidder)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, Bidder.class));
    }

    public CompletableFuture<Void> deleteBidderAsync(long idBidder) {
        HttpRequest req = requestBuilder("/api/v1/bidders/" + idBidder, true).DELETE().build();
        return sendRawAsync(req).thenApply(resp -> null);
    }

    // --- Sesi Lelang (50k rows) ---
    public CompletableFuture<PagedList<SesiLelang>> listSesiLelangAsync(int page, int limit, String search, String status) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(page));
        params.put("limit", String.valueOf(limit));
        putIfPresent(params, "search", search);
        putIfNotAll(params, "status", status);
        HttpRequest req = requestBuilder("/api/v1/sesi-lelang" + buildQuery(params), true).GET().build();
        Type listType = new TypeToken<List<SesiLelang>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parsePaged(resp.statusCode, resp.body, listType, page, limit));
    }

    public CompletableFuture<SesiLelang> createSesiLelangAsync(SesiLelang sesi) {
        HttpRequest req = requestBuilder("/api/v1/sesi-lelang", true)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(sesi)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, SesiLelang.class));
    }

    public CompletableFuture<SesiLelang> updateSesiLelangAsync(SesiLelang sesi) {
        HttpRequest req = requestBuilder("/api/v1/sesi-lelang/" + sesi.getId(), true)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(sesi)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, SesiLelang.class));
    }

    public CompletableFuture<Void> deleteSesiLelangAsync(long sesiId) {
        HttpRequest req = requestBuilder("/api/v1/sesi-lelang/" + sesiId, true).DELETE().build();
        return sendRawAsync(req).thenApply(resp -> null);
    }

    // --- Jenis Pajak ---
    public CompletableFuture<List<JenisPajak>> listJenisPajakAsync() {
        HttpRequest req = requestBuilder("/api/v1/jenis-pajak", true).GET().build();
        Type listType = new TypeToken<List<JenisPajak>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parseList(resp.statusCode, resp.body, listType));
    }

    public CompletableFuture<JenisPajak> createJenisPajakAsync(JenisPajak pajak) {
        HttpRequest req = requestBuilder("/api/v1/jenis-pajak", true)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(pajak)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, JenisPajak.class));
    }

    public CompletableFuture<JenisPajak> updateJenisPajakAsync(JenisPajak pajak) {
        HttpRequest req = requestBuilder("/api/v1/jenis-pajak/" + pajak.getId(), true)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(pajak)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, JenisPajak.class));
    }

    public CompletableFuture<Void> deleteJenisPajakAsync(long id) {
        HttpRequest req = requestBuilder("/api/v1/jenis-pajak/" + id, true).DELETE().build();
        return sendRawAsync(req).thenApply(resp -> null);
    }

    // --- Metode Pembayaran ---
    public CompletableFuture<List<MetodePembayaran>> listMetodePembayaranAsync() {
        HttpRequest req = requestBuilder("/api/v1/metode-pembayaran", true).GET().build();
        Type listType = new TypeToken<List<MetodePembayaran>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parseList(resp.statusCode, resp.body, listType));
    }

    public CompletableFuture<MetodePembayaran> createMetodePembayaranAsync(MetodePembayaran metode) {
        HttpRequest req = requestBuilder("/api/v1/metode-pembayaran", true)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(metode)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, MetodePembayaran.class));
    }

    public CompletableFuture<MetodePembayaran> updateMetodePembayaranAsync(MetodePembayaran metode) {
        HttpRequest req = requestBuilder("/api/v1/metode-pembayaran/" + metode.getId(), true)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(metode)))
                .build();
        return sendRawAsync(req).thenApply(resp -> parseObject(resp.statusCode, resp.body, MetodePembayaran.class));
    }

    public CompletableFuture<Void> deleteMetodePembayaranAsync(long id) {
        HttpRequest req = requestBuilder("/api/v1/metode-pembayaran/" + id, true).DELETE().build();
        return sendRawAsync(req).thenApply(resp -> null);
    }

    // --- Transaksi Escrow (500k rows) ---
    public CompletableFuture<PagedList<TransaksiEscrow>> listEscrowAsync(int page, int limit,
                                                                         String search, String status) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(page));
        params.put("limit", String.valueOf(limit));
        putIfPresent(params, "search", search);
        putIfNotAll(params, "status", status);
        HttpRequest req = requestBuilder("/api/v1/escrow" + buildQuery(params), true).GET().build();
        Type listType = new TypeToken<List<TransaksiEscrow>>() {}.getType();
        return sendRawAsync(req).thenApply(resp -> parsePaged(resp.statusCode, resp.body, listType, page, limit));
    }

    // -------------------------------------------------------------------------
    // HTTP Transport & Error Mapping
    // -------------------------------------------------------------------------

    private static final class RawResponse {
        final int statusCode;
        final String body;
        RawResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = body;
        }
    }

    private HttpRequest.Builder requestBuilder(String path, boolean includeAuth) {
        return requestBuilder(path, includeAuth ? bearerToken : null);
    }

    private HttpRequest.Builder requestBuilder(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(Modul34Config.HTTP_REQUEST_TIMEOUT_SECONDS))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private CompletableFuture<RawResponse> sendRawAsync(HttpRequest request) {
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(response -> {
                    int status = response.statusCode();
                    String body = response.body();
                    if (status < 200 || status >= 300) {
                        throw new CompletionException(parseApiError(status, body));
                    }
                    return new RawResponse(status, body);
                });
    }

    private ApiException parseApiError(int httpStatus, String body) {
        int code = httpStatus;
        String message = null;
        if (body != null && !body.isBlank()) {
            try {
                JsonElement root = JsonParser.parseString(body);
                if (root.isJsonObject()) {
                    JsonObject obj = root.getAsJsonObject();
                    if (obj.has("code") && obj.get("code").isJsonPrimitive()) {
                        try {
                            int parsedCode = obj.get("code").getAsInt();
                            // Hanya override jika berada pada rentang status HTTP error yang sah.
                            if (parsedCode >= 400 && parsedCode <= 599) {
                                code = parsedCode;
                            }
                        } catch (Exception ignored) {}
                    }
                    message = getString(obj, "message", "error");
                }
            } catch (Exception ignored) {
                // fallback ke potongan body mentah di bawah
            }
            if (message == null || message.isBlank()) {
                String trimmed = body.trim();
                message = trimmed.length() > 180 ? trimmed.substring(0, 180) + "..." : trimmed;
            }
        }
        return new ApiException(code, message);
    }

    private JsonElement unwrapDataElement(int httpStatus, String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        JsonElement root = JsonParser.parseString(body);
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("success") && !obj.get("success").isJsonNull() && !obj.get("success").getAsBoolean()) {
                int code = (httpStatus >= 400 && httpStatus <= 599) ? httpStatus : 400;
                if (obj.has("code") && obj.get("code").isJsonPrimitive()) {
                    try {
                        int parsed = obj.get("code").getAsInt();
                        if (parsed >= 400 && parsed <= 599) {
                            code = parsed;
                        }
                    } catch (Exception ignored) {}
                }
                String msg = getString(obj, "message", "error");
                throw new CompletionException(new ApiException(code, msg));
            }
            if (obj.has("data") && !obj.get("data").isJsonNull()) {
                return obj.get("data");
            }
        }
        return root;
    }

    private <T> T parseObject(int httpStatus, String body, Class<T> type) {
        JsonElement data = unwrapDataElement(httpStatus, body);
        if (data == null || data.isJsonNull()) {
            return null;
        }
        return gson.fromJson(data, type);
    }

    private <T> List<T> parseList(int httpStatus, String body, Type listType) {
        JsonElement data = unwrapDataElement(httpStatus, body);
        if (data == null || data.isJsonNull()) {
            return new ArrayList<>();
        }
        if (data.isJsonArray()) {
            List<T> list = gson.fromJson(data, listType);
            return list != null ? list : new ArrayList<>();
        }
        if (data.isJsonObject()) {
            JsonObject obj = data.getAsJsonObject();
            if (obj.has("items") && obj.get("items").isJsonArray()) {
                List<T> list = gson.fromJson(obj.get("items"), listType);
                return list != null ? list : new ArrayList<>();
            }
        }
        return new ArrayList<>();
    }

    private <T> PagedList<T> parsePaged(int httpStatus, String body, Type listType, int reqPage, int reqLimit) {
        JsonElement data = unwrapDataElement(httpStatus, body);
        if (data == null || data.isJsonNull()) {
            return new PagedList<>(List.of(), reqPage, reqLimit, 0, 1);
        }
        if (data.isJsonArray()) {
            JsonArray arr = data.getAsJsonArray();
            List<T> items = gson.fromJson(arr, listType);
            long total = items != null ? items.size() : 0;
            return new PagedList<>(items, reqPage, reqLimit, total, 1);
        }
        if (data.isJsonObject()) {
            JsonObject obj = data.getAsJsonObject();
            List<T> items = new ArrayList<>();
            if (obj.has("items") && obj.get("items").isJsonArray()) {
                List<T> parsed = gson.fromJson(obj.get("items"), listType);
                if (parsed != null) items = parsed;
            } else if (obj.has("rows") && obj.get("rows").isJsonArray()) {
                List<T> parsed = gson.fromJson(obj.get("rows"), listType);
                if (parsed != null) items = parsed;
            }

            int page = reqPage;
            int limit = reqLimit;
            long total = items.size();
            int totalPages = 1;
            JsonObject meta = obj.has("pagination") && obj.get("pagination").isJsonObject()
                    ? obj.getAsJsonObject("pagination")
                    : obj;
            if (meta.has("page")) page = safeInt(meta.get("page"), reqPage);
            if (meta.has("limit")) limit = safeInt(meta.get("limit"), reqLimit);
            if (meta.has("total_records")) total = safeLong(meta.get("total_records"), total);
            else if (meta.has("total")) total = safeLong(meta.get("total"), total);
            if (meta.has("total_pages")) {
                totalPages = safeInt(meta.get("total_pages"), 1);
            } else if (limit > 0) {
                long pages = total == 0 ? 1L : ((total - 1L) / limit) + 1L;
                totalPages = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, pages));
            }

            return new PagedList<>(items, page, limit, total, totalPages);
        }
        return new PagedList<>(List.of(), reqPage, reqLimit, 0, 1);
    }

    private static void putIfPresent(Map<String, String> map, String key, String value) {
        if (value != null && !value.isBlank()) {
            map.put(key, value.trim());
        }
    }

    private static void putIfNotAll(Map<String, String> map, String key, String value) {
        if (value != null && !value.isBlank() && !"ALL".equalsIgnoreCase(value.trim())
                && !"Semua".equalsIgnoreCase(value.trim())) {
            map.put(key, value.trim());
        }
    }

    private static String buildQuery(Map<String, String> params) {
        StringJoiner sj = new StringJoiner("&");
        for (Map.Entry<String, String> e : params.entrySet()) {
            sj.add(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                    + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        String qs = sj.toString();
        return qs.isEmpty() ? "" : "?" + qs;
    }

    private static String getString(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull() && obj.get(key).isJsonPrimitive()) {
                return obj.get(key).getAsString();
            }
        }
        return null;
    }

    private static int safeInt(JsonElement el, int fallback) {
        try { return el.getAsInt(); } catch (Exception e) { return fallback; }
    }

    private static long safeLong(JsonElement el, long fallback) {
        try { return el.getAsLong(); } catch (Exception e) { return fallback; }
    }

    /**
     * Menunggu CompletableFuture dengan dukungan pembatalan thread dari SwingWorker.cancel(true).
     */
    public static <T> T await(CompletableFuture<T> future) throws Exception {
        try {
            return future.get();
        } catch (InterruptedException ie) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new CancellationException("Permintaan dibatalkan");
        } catch (ExecutionException ee) {
            Throwable cause = ee.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new Exception(cause != null ? cause.getMessage() : ee.getMessage(), cause);
        } catch (CompletionException ce) {
            Throwable cause = ce.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new Exception(cause != null ? cause.getMessage() : ce.getMessage(), cause);
        }
    }

    /**
     * Exception API terstruktur untuk format error Go { "code": int, "message": string }
     * dengan terjemahan pesan berbahasa Indonesia untuk dialog UI.
     */
    public static class ApiException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final int statusCode;
        private final String serverMessage;

        public ApiException(int statusCode, String serverMessage) {
            super(buildDisplayMessage(statusCode, serverMessage));
            this.statusCode = statusCode;
            this.serverMessage = serverMessage;
        }

        public int getStatusCode() { return statusCode; }
        public String getServerMessage() { return serverMessage; }

        public String getDialogTitle() {
            return switch (statusCode) {
                case 400 -> "Input Tidak Valid (400)";
                case 401 -> "Sesi Berakhir (401)";
                case 402 -> "Saldo Tidak Cukup (402)";
                case 403 -> "Akses Ditolak (403)";
                case 404 -> "Data Tidak Ditemukan (404)";
                case 409 -> "Konflik Status Sesi (409)";
                case 422 -> "Nominal Tidak Valid (422)";
                case 500 -> "Error Server (500)";
                default -> "Kesalahan API (" + statusCode + ")";
            };
        }

        private static String buildDisplayMessage(int code, String serverMsg) {
            String summary = switch (code) {
                case 400 -> "Input yang dikirim tidak valid. Periksa kembali kolom formulir Anda.";
                case 401 -> "Sesi login telah berakhir atau token tidak valid. Silakan login ulang.";
                case 402 -> "Saldo tersedia bidder tidak mencukupi untuk memproses operasi ini.";
                case 403 -> "Akses ditolak. Fitur ini hanya tersedia untuk akun dengan role operator atau admin.";
                case 404 -> "Data yang diminta tidak ditemukan di server.";
                case 409 -> "Sesi lelang sudah tidak aktif atau sudah pernah difinalisasi.";
                case 422 -> "Nominal yang dimasukkan tidak valid atau tidak memenuhi ketentuan minimum.";
                case 500 -> "Terjadi kesalahan internal pada server backend.";
                default -> "Permintaan ke server gagal dengan kode HTTP " + code + ".";
            };
            if (serverMsg != null && !serverMsg.isBlank()) {
                return summary + "\nDetail server: " + serverMsg;
            }
            return summary;
        }
    }
}
