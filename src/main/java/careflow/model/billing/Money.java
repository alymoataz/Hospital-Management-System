package careflow.model.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

// Helper for money amounts. Amounts use BigDecimal with 2 decimal places,
// because double cannot store values like 0.10 exactly.
public final class Money {

    public static final BigDecimal ZERO = new BigDecimal("0.00");

    private Money() {
        // only static methods
    }

    // Rounds to 2 decimal places.
    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    // True for amounts like 10.555 that have more than 2 decimal places.
    public static boolean hasMoreThanTwoDecimals(BigDecimal amount) {
        return amount.stripTrailingZeros().scale() > 2;
    }

    // Turns typed text like "150" or "150.50" into an amount.
    // Scenario 1 (invalid amount): empty text, letters, or more than 2 decimal places.
    public static BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Enter an amount.");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + text.trim() + "\" is not a valid amount. Use a number like 150 or 150.50.");
        }
        if (hasMoreThanTwoDecimals(amount)) {
            throw new IllegalArgumentException("An amount can have at most 2 decimal places.");
        }
        return round(amount);
    }

    // Formats an amount for the screen, for example 1,250.50.
    public static String format(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return format.format(amount);
    }
}