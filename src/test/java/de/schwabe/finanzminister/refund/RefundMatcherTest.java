package de.schwabe.finanzminister.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RefundMatcherTest {

    private static final RefundItem REFUND = item(100, "2026-11-19", "6817.12", "Familie");

    /**
     * The eight flight bookings of November that the family transfer paid back.
     */
    private static final List<RefundItem> FLIGHTS = List.of(
            item(1, "2026-11-21", "-79.90", "Finnair"),
            item(2, "2026-11-21", "-79.90", "Finnair"),
            item(3, "2026-11-21", "-79.90", "Finnair"),
            item(4, "2026-11-21", "-79.90", "Finnair"),
            item(5, "2026-11-21", "-1300.47", "Finnair"),
            item(6, "2026-11-21", "-1732.35", "Finnair"),
            item(7, "2026-11-21", "-1732.35", "Finnair"),
            item(8, "2026-11-21", "-1732.35", "Finnair"));

    private static final List<RefundItem> OTHER = List.of(
            item(20, "2026-11-01", "-650.00", "Vermieter"),
            item(21, "2026-11-03", "-52.10", "Supermarkt"),
            item(22, "2026-11-25", "3074.00", "Arbeitgeber"),
            item(23, "2026-11-28", "-1747.00", "Kredit"));

    @Test
    void refundFindsAllExpensesOfOneCounterpartyAddingUpExactly() {
        final List<Long> suggested = RefundMatcher.suggest(REFUND, concat(FLIGHTS, OTHER));

        assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L), suggested.stream().sorted().toList());
    }

    @Test
    void expenseFindsTheLargerRefundAndTheOtherExpenses() {
        final List<RefundItem> candidates = concat(FLIGHTS.subList(1, 8), concat(OTHER, List.of(REFUND)));

        final List<Long> suggested = RefundMatcher.suggest(FLIGHTS.get(0), candidates);

        assertEquals(List.of(2L, 3L, 4L, 5L, 6L, 7L, 8L, 100L), suggested.stream().sorted().toList());
    }

    @Test
    void singleExactCounterpartIsFound() {
        final RefundItem purchase = item(1, "2026-03-01", "-49.99", "Shop");
        final List<Long> suggested = RefundMatcher.suggest(purchase, List.of(
                item(2, "2026-03-02", "10.00", "Shop"),
                item(3, "2026-03-15", "49.99", "Shop")));

        assertEquals(List.of(3L), suggested);
    }

    @Test
    void mixedCounterpartiesAreTriedAfterSingleOnes() {
        final RefundItem dinner = item(1, "2026-03-01", "-90.00", "Restaurant");
        final List<Long> suggested = RefundMatcher.suggest(dinner, List.of(
                item(2, "2026-03-02", "30.00", "Anna"),
                item(3, "2026-03-03", "60.00", "Ben"),
                item(4, "2026-03-04", "45.00", "Carla")));

        assertEquals(List.of(2L, 3L), suggested.stream().sorted().toList());
    }

    @Test
    void noExactMatchSuggestsNothing() {
        final RefundItem purchase = item(1, "2026-03-01", "-100.00", "Shop");

        assertEquals(List.of(), RefundMatcher.suggest(purchase, List.of(
                item(2, "2026-03-02", "30.00", "Shop"),
                item(3, "2026-03-03", "60.00", "Shop"))));
        assertEquals(List.of(), RefundMatcher.suggest(purchase, List.of()));
    }

    @Test
    void zeroAmountSuggestsNothing() {
        final RefundItem zero = item(1, "2026-03-01", "0.00", "Shop");

        assertEquals(List.of(), RefundMatcher.suggest(zero, List.of(item(2, "2026-03-02", "0.00", "Shop"))));
    }

    @Test
    void largeCandidateListsStayBounded() {
        final List<RefundItem> many = LongStream.rangeClosed(1, 200)
                .mapToObj(id -> item(id, "2026-03-01", "-" + (id * 7 + 0.13), "Shop " + id))
                .toList();
        final RefundItem refund = item(1000, "2026-03-01", "0.01", "Nobody");

        assertEquals(List.of(), RefundMatcher.suggest(refund, many));
    }

    private static List<RefundItem> concat(final List<RefundItem> first, final List<RefundItem> second) {
        return Stream.concat(first.stream(), second.stream()).toList();
    }

    private static RefundItem item(final long id, final String date, final String amount, final String counterparty) {
        return new RefundItem(id, LocalDate.parse(date), new BigDecimal(amount), Optional.of(counterparty));
    }
}
