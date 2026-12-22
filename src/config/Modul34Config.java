package config;

import java.time.ZoneId;

/**
 * Konfigurasi terpusat untuk Modul 3 & Modul 4 (Client-Tier Java Swing).
 * Nilai default mengarah ke Go REST API (:8081) dan Node.js WebSocket Server (:8080/ws),
 * dan dapat dioverride melalui system property atau environment variable.
 */
public final class Modul34Config {
    private Modul34Config() {}

    public static final String API_BASE_URL = resolve(
            "alosaurus.api.baseUrl",
            "ALOSAURUS_API_BASE_URL",
            "http://127.0.0.1:8081");

    public static final String WS_URL = resolve(
            "alosaurus.ws.url",
            "ALOSAURUS_WS_URL",
            "ws://127.0.0.1:8080/ws");

    public static final int HTTP_CONNECT_TIMEOUT_SECONDS = 5;
    public static final int HTTP_REQUEST_TIMEOUT_SECONDS = 15;
    public static final int WS_RECONNECT_DELAY_MS = 5000;

    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final Integer[] PAGE_SIZE_OPTIONS = { 25, 50, 100, 250 };

    public static final double DEFAULT_PLATFORM_FEE_PCT = 0.05;
    public static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");

    private static String resolve(String sysProp, String envKey, String fallback) {
        String propVal = System.getProperty(sysProp);
        if (propVal != null && !propVal.isBlank()) {
            return stripTrailingSlash(propVal.trim());
        }
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return stripTrailingSlash(envVal.trim());
        }
        return fallback;
    }

    private static String stripTrailingSlash(String url) {
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }
}
