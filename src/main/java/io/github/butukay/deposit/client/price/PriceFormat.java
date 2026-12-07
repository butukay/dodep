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
}
