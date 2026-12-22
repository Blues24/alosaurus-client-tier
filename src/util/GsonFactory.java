package util;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import config.Modul34Config;

/**
 * Shared Gson instance dengan TypeAdapter khusus untuk timestamp RFC 3339 (Go backend)
 * serta fallback format WebSocket "YYYY-MM-DD HH:MM:SS" pada zona Asia/Jakarta (+07:00).
 */
public final class GsonFactory {
    private static final DateTimeFormatter WS_FALLBACK_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DISPLAY_WIB_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss 'WIB'").withZone(Modul34Config.JAKARTA_ZONE);
    private static final DateTimeFormatter INPUT_WIB_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(Modul34Config.JAKARTA_ZONE);

    private static final Gson INSTANCE = new GsonBuilder()
            .registerTypeAdapter(Instant.class, new InstantTypeAdapter())
            .create();

    private GsonFactory() {}

    public static Gson get() {
        return INSTANCE;
    }

    /**
     * Mem-parse string timestamp dari Go REST API (RFC 3339) maupun fallback WebSocket
     * ("YYYY-MM-DD HH:MM:SS") sebagai Asia/Jakarta (+07:00).
     */
    public static Instant parseTimestamp(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty() || "null".equalsIgnoreCase(value) || value.startsWith("0001-01-01")) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(value, WS_FALLBACK_FMT);
            return ldt.atZone(Modul34Config.JAKARTA_ZONE).toInstant();
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(value);
            return ldt.atZone(Modul34Config.JAKARTA_ZONE).toInstant();
        } catch (DateTimeParseException ignored) {
        }
        return null;
    }

    public static String formatDisplayWib(Instant instant) {
        if (instant == null) {
            return "-";
        }
        return DISPLAY_WIB_FMT.format(instant);
    }

    public static String formatInputWib(Instant instant) {
        if (instant == null) {
            return "";
        }
        return INPUT_WIB_FMT.format(instant);
    }

    public static String toRfc3339(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    private static final class InstantTypeAdapter extends TypeAdapter<Instant> {
        @Override
        public void write(JsonWriter out, Instant value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.toString());
            }
        }

        @Override
        public Instant read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            if (in.peek() == JsonToken.NUMBER) {
                long epoch = in.nextLong();
                return epoch > 999_999_999_999L
                        ? Instant.ofEpochMilli(epoch)
                        : Instant.ofEpochSecond(epoch);
            }
            return parseTimestamp(in.nextString());
        }
    }
}
