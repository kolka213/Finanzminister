package de.schwabe.finanzminister.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RefundNettingTest {

    @Test
    void exactRefundNetsEverything() {
        final Map<Long, BigDecimal> netted = RefundNetting.net(List.of(
                item(1, "2026-11-21", "-79.90"),
                item(2, "2026-11-21", "-1732.35"),
                item(3, "2026-11-19", "1812.25")));

        assertAmount("-79.90", netted.get(1L));
        assertAmount("-1732.35", netted.get(2L));
        assertAmount("1812.25", netted.get(3L));
    }

    @Test
    void partialRefundLeavesTheRemainderOnTheLatestExpense() {
        final Map<Long, BigDecimal> netted = RefundNetting.net(List.of(
                item(2, "2026-03-10", "-200.00"),
                item(1, "2026-03-01", "-300.00"),
                item(3, "2026-03-20", "450.00")));

        assertAmount("-300.00", netted.get(1L));
        assertAmount("-150.00", netted.get(2L));
        assertAmount("450.00", netted.get(3L));
    }

    @Test
    void refundLargerThanTheExpenseKeepsTheRestAsIncome() {
        final Map<Long, BigDecimal> netted = RefundNetting.net(List.of(
                item(1, "2026-03-01", "-100.00"),
                item(2, "2026-03-02", "60.00"),
                item(3, "2026-03-03", "60.00")));

        assertAmount("-100.00", netted.get(1L));
        assertAmount("60.00", netted.get(2L));
        assertAmount("40.00", netted.get(3L));
    }

    @Test
    void sameDayIsOrderedById() {
        final Map<Long, BigDecimal> netted = RefundNetting.net(List.of(
                item(5, "2026-03-01", "-10.00"),
                item(4, "2026-03-01", "-10.00"),
                item(6, "2026-03-01", "15.00")));

        assertAmount("-10.00", netted.get(4L));
        assertAmount("-5.00", netted.get(5L));
    }

    @Test
    void oneSideOnlyOrZeroAmountsNetNothing() {
        final Map<Long, BigDecimal> netted = RefundNetting.net(List.of(
                item(1, "2026-03-01", "-10.00"),
                item(2, "2026-03-02", "0.00")));

        assertAmount("0", netted.get(1L));
        assertAmount("0", netted.get(2L));
    }

    @Test
    void sideTotalsAreAbsolute() {
        final List<RefundItem> items = List.of(item(1, "2026-03-01", "-10.50"), item(2, "2026-03-01", "-0.50"),
                item(3, "2026-03-01", "4.00"));

        assertAmount("11.00", RefundNetting.sideTotal(items, RefundItem::isDebit));
        assertAmount("4.00", RefundNetting.sideTotal(items, RefundItem::isCredit));
    }

    static RefundItem item(final long id, final String date, final String amount) {
        return new RefundItem(id, LocalDate.parse(date), new BigDecimal(amount), Optional.empty());
    }

    private static void assertAmount(final String expected, final BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was "
                + actual);
    }
}
