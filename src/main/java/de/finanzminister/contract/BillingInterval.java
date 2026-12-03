package de.finanzminister.contract;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

/**
 * Abrechnungsintervall eines Vertrags mit typischem Abstand zwischen zwei Abbuchungen in Tagen.
 */
public enum BillingInterval {
    WEEKLY(7, 5, 9, 52, 12),
    MONTHLY(30, 25, 36, 1, 1),
    QUARTERLY(91, 80, 100, 1, 3),
    HALF_YEARLY(182, 165, 200, 1, 6),
    YEARLY(365, 340, 390, 1, 12);

    private final int typicalDays;
    private final int minDays;
    private final int maxDays;
    private final int perMonthNumerator;
    private final int perMonthDenominator;

    BillingInterval(final int typicalDays, final int minDays, final int maxDays, final int perMonthNumerator,
            final int perMonthDenominator) {
        this.typicalDays = typicalDays;
        this.minDays = minDays;
        this.maxDays = maxDays;
        this.perMonthNumerator = perMonthNumerator;
        this.perMonthDenominator = perMonthDenominator;
    }

    public int typicalDays() {
        return this.typicalDays;
    }

    public boolean fits(final long days) {
        return days >= this.minDays && days <= this.maxDays;
    }

    public static Optional<BillingInterval> forGap(final long days) {
        return Arrays.stream(values()).filter(interval -> interval.fits(days)).findFirst();
    }

    public LocalDate next(final LocalDate last) {
        return switch (this) {
            case WEEKLY -> last.plusWeeks(1);
            case MONTHLY -> last.plusMonths(1);
            case QUARTERLY -> last.plusMonths(3);
            case HALF_YEARLY -> last.plusMonths(6);
            case YEARLY -> last.plusYears(1);
        };
    }

    /**
     * Rechnet einen Betrag pro Intervall auf einen Monatsbetrag um.
     */
    public BigDecimal toMonthly(final BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(this.perMonthNumerator))
                .divide(BigDecimal.valueOf(this.perMonthDenominator), 2, RoundingMode.HALF_UP);
    }
}
