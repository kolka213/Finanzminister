package de.schwabe.finanzminister.refund;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Calculates which part of each booking in a refund link is offset by the other side.
 * <p>
 * The offset is the smaller of the two sides: {@code min(sum of debits, sum of credits)}. It is assigned to the
 * bookings of each side in date order, so the oldest bookings are offset first and a remainder stays on the
 * latest ones. Example: flights of 300 + 200 and a refund of 450 offset 300 + 150 of the flights and the whole
 * refund; 50 of the second flight still counts as expense.
 */
public final class RefundNetting {

    private static final Comparator<RefundItem> DATE_ORDER = Comparator.comparing(RefundItem::date)
            .thenComparingLong(RefundItem::id);

    private RefundNetting() {
    }

    /**
     * @return the netted amount per booking id, with the sign of the booking's amount
     */
    public static Map<Long, BigDecimal> net(final List<RefundItem> items) {
        final BigDecimal debits = RefundNetting.sideTotal(items, RefundItem::isDebit);
        final BigDecimal credits = RefundNetting.sideTotal(items, RefundItem::isCredit);
        final BigDecimal offset = debits.min(credits);
        final Map<Long, BigDecimal> netted = new HashMap<>();
        items.forEach(item -> netted.put(item.id(), BigDecimal.ZERO));
        RefundNetting.assign(items, RefundItem::isDebit, offset, netted);
        RefundNetting.assign(items, RefundItem::isCredit, offset, netted);
        return netted;
    }

    /**
     * Sum of the absolute amounts of one side.
     */
    public static BigDecimal sideTotal(final List<RefundItem> items, final Predicate<RefundItem> side) {
        return items.stream()
                .filter(side)
                .map(item -> item.amount().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void assign(final List<RefundItem> items, final Predicate<RefundItem> side,
            final BigDecimal offset, final Map<Long, BigDecimal> netted) {
        final BigDecimal[] remaining = {offset};
        items.stream()
                .filter(side)
                .sorted(DATE_ORDER)
                .forEach(item -> {
                    final BigDecimal part = item.amount().abs().min(remaining[0]);
                    remaining[0] = remaining[0].subtract(part);
                    netted.put(item.id(), item.isDebit() ? part.negate() : part);
                });
    }
}
