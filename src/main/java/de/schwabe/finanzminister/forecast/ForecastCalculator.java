package de.schwabe.finanzminister.forecast;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Projects the balance day by day: recurring payments on their expected dates, variable spending
 * spread evenly over all days.
 *
 * <p>A recurring payment that is overdue by at most {@link #OVERDUE_GRACE_DAYS} days is still expected and
 * counted tomorrow, since debits are often booked a few days late. Older overdue occurrences are treated as
 * skipped.
 */
public final class ForecastCalculator {

    static final int OVERDUE_GRACE_DAYS = 7;
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);
    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);
    private static final int SCALE = 2;

    /**
     * @param variableMonthly estimated variable spending per month, as a positive amount
     */
    public Forecast calculate(final LocalDate today, final LocalDate until, final BigDecimal balance,
            final List<RecurringItem> items, final BigDecimal variableMonthly) {
        final List<ForecastEntry> entries = items.stream()
                .flatMap(item -> this.occurrences(item, today, until))
                .sorted(Comparator.comparing(ForecastEntry::date).thenComparing(ForecastEntry::name))
                .toList();
        final BigDecimal variableDaily = variableMonthly.multiply(MONTHS_PER_YEAR)
                .divide(DAYS_PER_YEAR, 10, RoundingMode.HALF_UP);
        final List<ForecastPoint> points = this.points(today, until, balance, entries, variableDaily);
        final ForecastPoint lowest = points.stream()
                .min(Comparator.comparing(ForecastPoint::balance))
                .orElseThrow();
        final LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        final BigDecimal endOfMonth = this.balanceOn(points, monthEnd.isAfter(until) ? until : monthEnd);
        final List<ForecastPoint> monthEnds = points.stream()
                .filter(point -> point.date().getDayOfMonth() == point.date().lengthOfMonth())
                .toList();
        return new Forecast(true, today, until, balance.setScale(SCALE, RoundingMode.HALF_UP), endOfMonth,
                points.get(points.size() - 1).balance(), lowest, variableMonthly.setScale(SCALE, RoundingMode.HALF_UP),
                this.monthly(items, ForecastEntryKind.INCOME), this.monthly(items, ForecastEntryKind.CONTRACT),
                points, monthEnds, entries);
    }

    /**
     * Result without any account balance: nothing to project.
     */
    public Forecast unavailable(final LocalDate today, final LocalDate until) {
        return new Forecast(false, today, until, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new ForecastPoint(today, BigDecimal.ZERO), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                List.of(), List.of(), List.of());
    }

    private Stream<ForecastEntry> occurrences(final RecurringItem item, final LocalDate today, final LocalDate until) {
        final LocalDate graceStart = today.minusDays(OVERDUE_GRACE_DAYS);
        final LocalDate tomorrow = today.plusDays(1);
        return Stream.iterate(item.nextDue(), date -> !date.isAfter(until), item.interval()::next)
                .map(date -> date.isAfter(today) ? Optional.of(date)
                        : Optional.of(tomorrow).filter(next -> !date.isBefore(graceStart) && !next.isAfter(until)))
                .flatMap(Optional::stream)
                .map(date -> new ForecastEntry(date, item.name(), item.kind(),
                        item.amount().setScale(SCALE, RoundingMode.HALF_UP)));
    }

    private List<ForecastPoint> points(final LocalDate today, final LocalDate until, final BigDecimal balance,
            final List<ForecastEntry> entries, final BigDecimal variableDaily) {
        final long days = ChronoUnit.DAYS.between(today, until);
        return Stream.iterate(0L, day -> day <= days, day -> day + 1)
                .map(day -> {
                    final LocalDate date = today.plusDays(day);
                    final BigDecimal recurring = entries.stream()
                            .filter(entry -> !entry.date().isAfter(date))
                            .map(ForecastEntry::amount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    final BigDecimal value = balance.add(recurring)
                            .subtract(variableDaily.multiply(BigDecimal.valueOf(day)));
                    return new ForecastPoint(date, value.setScale(SCALE, RoundingMode.HALF_UP));
                })
                .toList();
    }

    private BigDecimal balanceOn(final List<ForecastPoint> points, final LocalDate date) {
        return points.stream()
                .filter(point -> point.date().equals(date))
                .map(ForecastPoint::balance)
                .findFirst()
                .orElseThrow();
    }

    private BigDecimal monthly(final List<RecurringItem> items, final ForecastEntryKind kind) {
        return items.stream()
                .filter(item -> item.kind() == kind)
                .map(item -> item.interval().toMonthly(item.amount().abs()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(SCALE, RoundingMode.HALF_UP);
    }
}
