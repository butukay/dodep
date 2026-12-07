package io.github.butukay.deposit.client.price;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class PriceFormat {
    private static String language;
    private static NumberFormat format;

    private PriceFormat() {}

    public static String value(long cents, String languageCode) {
        if (!languageCode.equals(language)) {
            language = languageCode;
            format = NumberFormat.getNumberInstance(Locale.forLanguageTag(languageCode.replace('_', '-')));
            format.setMaximumFractionDigits(2);
        }
        return cents % 100 == 0 ? format.format(cents / 100) : format.format(BigDecimal.valueOf(cents, 2));
    }

    public static String compact(long cents) {
        double v = cents / 100.0;
        if (v >= 1_000_000_000.0) return formatShort(v / 1_000_000_000.0, "B");
        if (v >= 1_000_000.0) return formatShort(v / 1_000_000.0, "M");
        if (v >= 10_000.0) return formatShort(v / 1_000.0, "k");
        return cents % 100 == 0 ? Long.toString(cents / 100) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static String formatShort(double num, String suffix) {
        String s = num >= 100.0 ? String.format(Locale.ROOT, "%.0f", num)
                : String.format(Locale.ROOT, "%.1f", num).replaceAll("\\.0$", "");
        return s + suffix;
    }
}
