package api;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

import com.google.gson.Gson;

import config.Modul34Config;

public class ApiClient {
    public static final String BASE_URL = Modul34Config.API_BASE_URL;

    protected final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    protected final Gson gson = new Gson();

    protected <T> T sendAndParse(HttpRequest request, Type responseType) throws Exception {
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String body = response.body();

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("HTTP " + response.statusCode() + ": " + extractErrorMessage(body));
        }

        ApiResponse<T> apiResp = gson.fromJson(body, responseType);
        if (apiResp == null) {
            throw new RuntimeException("Respons server kosong atau tidak valid");
        }
        if (!apiResp.success) {
            throw new Exception(apiResp.message != null ? apiResp.message : "Permintaan gagal");
        }
        return apiResp.data;
    }

    protected HttpRequest.Builder requestBuilder(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json");
    }

    protected String buildQueryString(Map<String, String> params) {
        StringJoiner sj = new StringJoiner("&");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                sj.add(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }
        String qs = sj.toString();
        return qs.isEmpty() ? "" : "?" + qs;
    }

    private String extractErrorMessage(String body) {
        try {
            ApiResponse<?> resp = gson.fromJson(body, ApiResponse.class);
            if (resp != null && resp.message != null) {
                return resp.message;
            }
            return body != null ? body : "Unknown server error";
        } catch (Exception e) {
            return body != null ? body : "Invalid server response";
        }
    }

    public static class ApiResponse<T> {
        public boolean success;
        public T data;
        public String message;
    }
}
