package com.unibudget.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Formats monetary amounts in Malaysian Ringgit (RM).
 */
public final class CurrencyFormatter {

    private static final DecimalFormatSymbols FORMAT_SYMBOLS = new DecimalFormatSymbols(Locale.US);

    private CurrencyFormatter() {
    }

    public static String formatRinggit(double amount) {
        DecimalFormat formatter = new DecimalFormat("RM #,##0.00", FORMAT_SYMBOLS);
        return formatter.format(amount);
    }

    public static String formatRinggit(BigDecimal amount) {
        if (amount == null) {
            return formatRinggit(0.0);
        }
        return formatRinggit(amount.doubleValue());
    }

    public static String formatPercentage(double percentage) {
        DecimalFormat formatter = new DecimalFormat("0.0'%'", FORMAT_SYMBOLS);
        return formatter.format(percentage);
    }
}
