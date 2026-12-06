package careflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

// Small helper for money values.

public final class Money {

    // Up to 9 digits, optionally followed by 1 or 2 decimals, e.g. "150" or "99.50".
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,9}(\\.\\d{1,2})?");

    private Money() {
        // Only static helpers, no objects need to be created
    }

    // Rounds an amount to 2 decimals.
    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    // Turns text typed by the user into an amount, or empty if the text is not a valid amount.
    // The format is checked first, so invalid input never causes an exception.
    public static Optional<BigDecimal> parse(String text) {
        String value = text == null ? "" : text.trim();
        if (!AMOUNT.matcher(value).matches()) {
            return Optional.empty();
        }
        return Optional.of(round(new BigDecimal(value)));
    }

    // Formats an amount for the screen, e.g. 1250.5 -> "1,250.50".
    public static String format(BigDecimal amount) {
        return String.format(Locale.US, "%,.2f", amount);
    }
}
