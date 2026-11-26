package gui.merch;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formats prices the same way everywhere, e.g. "P1,250.00" with the peso sign. */
public final class Money {
    private Money() {}

    // the escape below is the peso sign (escaped so the file compiles on any editor encoding)
    public static String format(BigDecimal amount) {
        if (amount == null) amount = BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "\u20B1" + nf.format(amount);
    }
}
