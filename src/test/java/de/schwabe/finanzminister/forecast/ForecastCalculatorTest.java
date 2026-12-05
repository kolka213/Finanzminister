package de.schwabe.finanzminister.forecast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.contract.BillingInterval;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ForecastCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private static final LocalDate UNTIL = LocalDate.of(2026, 5, 31);

    private final ForecastCalculator calculator = new ForecastCalculator();

    @Test
    void projectsRecurringPaymentsOnTheirDueDates() {
        final List<RecurringItem> items = List.of(
                new RecurringItem("Salary", ForecastEntryKind.INCOME, new BigDecimal("2500"),
                        BillingInterval.MONTHLY, LocalDate.of(2026, 3, 28)),
                new RecurringItem("Rent", ForecastEntryKind.CONTRACT, new BigDecimal("-900"),
                        BillingInterval.MONTHLY, LocalDate.of(2026, 4, 1)));

        final Forecast forecast = this.calculator.calculate(TODAY, UNTIL, new BigDecimal("1000"), items,
                BigDecimal.ZERO);

        assertTrue(forecast.available());
        assertEquals(83, forecast.points().size());
        assertEquals(this.amount("3500"), forecast.endOfMonth());
        assertEquals(this.amount("6700"), forecast.endBalance());
        assertEquals(new ForecastPoint(TODAY, this.amount("1000")), forecast.lowest());
        assertEquals(List.of(this.amount("3500"), this.amount("5100"), this.amount("6700")),
                forecast.monthEnds().stream().map(ForecastPoint::balance).toList());
        assertEquals(List.of(LocalDate.of(2026, 3, 28), LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 28),
                        LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 28)),
                forecast.entries().stream().map(ForecastEntry::date).toList());
        assertEquals(this.amount("2500"), forecast.incomeMonthly());
        assertEquals(this.amount("900"), forecast.fixedCostsMonthly());
    }

    @Test
    void spreadsVariableSpendingEvenlyAndFindsTheLowestBalance() {
        final List<RecurringItem> items = List.of(
                new RecurringItem("Insurance", ForecastEntryKind.CONTRACT, new BigDecimal("-1200"),
                        BillingInterval.YEARLY, LocalDate.of(2026, 3, 15)));

        final Forecast forecast = this.calculator.calculate(TODAY, LocalDate.of(2026, 3, 31),
                new BigDecimal("1000"), items, new BigDecimal("365"));

        // 365 per month are 12 per day; 21 days until the month end
        assertEquals(this.amount("-452"), forecast.endOfMonth());
        assertEquals(LocalDate.of(2026, 3, 31), forecast.lowest().date());
        assertEquals(this.amount("-260"), forecast.points().get(5).balance());
        assertEquals(this.amount("365"), forecast.variableMonthly());
        assertEquals(this.amount("100"), forecast.fixedCostsMonthly());
    }

    @Test
    void expectsRecentlyOverduePaymentsTomorrowAndSkipsOlderOnes() {
        final List<RecurringItem> items = List.of(
                new RecurringItem("Late", ForecastEntryKind.CONTRACT, new BigDecimal("-50"),
                        BillingInterval.MONTHLY, TODAY.minusDays(ForecastCalculator.OVERDUE_GRACE_DAYS)),
                new RecurringItem("Missed", ForecastEntryKind.CONTRACT, new BigDecimal("-20"),
                        BillingInterval.MONTHLY, LocalDate.of(2026, 2, 20)));

        final Forecast forecast = this.calculator.calculate(TODAY, LocalDate.of(2026, 3, 31),
                new BigDecimal("100"), items, BigDecimal.ZERO);

        assertEquals(List.of(
                        new ForecastEntry(TODAY.plusDays(1), "Late", ForecastEntryKind.CONTRACT, this.amount("-50")),
                        new ForecastEntry(LocalDate.of(2026, 3, 20), "Missed", ForecastEntryKind.CONTRACT,
                                this.amount("-20"))),
                forecast.entries());
        assertEquals(this.amount("30"), forecast.endOfMonth());
    }

    @Test
    void reportsUnavailableWithoutBalance() {
        final Forecast forecast = this.calculator.unavailable(TODAY, UNTIL);

        assertFalse(forecast.available());
        assertTrue(forecast.points().isEmpty());
    }

    private BigDecimal amount(final String value) {
        return new BigDecimal(value).setScale(2);
    }
}
