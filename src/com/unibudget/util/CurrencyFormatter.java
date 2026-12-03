package com.unibudget.util;

import java.util.Locale;

/**
 * Formats monetary amounts in Malaysian Ringgit (RM) and percentages.
 */
public final class CurrencyFormatter {

    private CurrencyFormatter() {
    }

    public static String formatRinggit(double amount) {
        return String.format(Locale.US, "RM %,.2f", amount);
    }

    public static String formatPercentage(double percentage) {
        return String.format(Locale.US, "%.1f%%", percentage);
    }
}
