package util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Formatter nominal IDR berbasis aritmetika integer/long eksak.
 * Jangan gunakan double atau float untuk menyimpan atau memformat nilai uang.
 */
public final class RupiahFormatter {
    private static final DecimalFormatSymbols ID_SYMBOLS;
    private static final ThreadLocal<DecimalFormat> INTEGER_FMT;
    private static final Pattern VALID_IDR_PATTERN = Pattern.compile("^-?(?:\\d+|\\d{1,3}(?:\\.\\d{3})+)$");
    private static final String MIN_LONG_FORMATTED = "-Rp 9.223.372.036.854.775.808";

    static {
        ID_SYMBOLS = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        ID_SYMBOLS.setGroupingSeparator('.');
        ID_SYMBOLS.setDecimalSeparator(',');
        INTEGER_FMT = ThreadLocal.withInitial(() -> new DecimalFormat("#,##0", ID_SYMBOLS));
    }

    private RupiahFormatter() {}

    public static String format(long amount) {
        if (amount == Long.MIN_VALUE) {
            return MIN_LONG_FORMATTED;
        }
        if (amount < 0) {
            return "-Rp " + INTEGER_FMT.get().format(Math.abs(amount));
        }
        return "Rp " + INTEGER_FMT.get().format(amount);
    }

    public static String formatOrDash(Long amount) {
        return amount == null ? "-" : format(amount);
    }

    public static String formatPlain(long amount) {
        return INTEGER_FMT.get().format(amount);
    }

    /**
     * Mem-parse input nominal dari text field menjadi long murni.
     * Menerima bilangan bulat murni ("1250000") atau grouping ribuan Indonesia yang sah ("Rp 1.250.000").
     * Menolak desimal, awalan '+', serta titik yang tidak membentuk grup 3 digit.
     */
    public static long parseStrict(String raw) {
        if (raw == null) {
            throw new NumberFormatException("Nominal kosong");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("Nominal kosong");
        }
        // Tangani awalan negatif sebelum "Rp" atau sesudahnya (mis. "-Rp 1.000" atau "Rp -1.000")
        boolean negative = false;
        if (trimmed.startsWith("-")) {
            negative = true;
            trimmed = trimmed.substring(1).trim();
        }
        trimmed = trimmed.replaceFirst("(?i)^rp\\s*", "").trim();
        if (trimmed.startsWith("-")) {
            if (negative) {
                throw new NumberFormatException("Format tanda negatif tidak valid");
            }
            negative = true;
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.startsWith("+")) {
            throw new NumberFormatException("Tanda '+' tidak diperbolehkan pada nominal IDR");
        }
        if (trimmed.contains(",")) {
            throw new NumberFormatException("Nominal IDR harus bilangan bulat tanpa desimal");
        }
        String withoutSpaces = trimmed.replace(" ", "").replace("_", "");
        if (!VALID_IDR_PATTERN.matcher(withoutSpaces).matches()) {
            throw new NumberFormatException("Format nominal IDR tidak valid (gunakan angka bulat atau pemisah ribuan 3 digit)");
        }
        String digits = withoutSpaces.replace(".", "");
        return Long.parseLong(negative ? "-" + digits : digits);
    }
}
