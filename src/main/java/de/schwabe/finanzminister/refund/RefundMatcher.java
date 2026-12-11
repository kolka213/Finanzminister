package de.schwabe.finanzminister.refund;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Suggests the bookings that complete a refund link for a booking, by exact amounts.
 * <p>
 * First a set of bookings on the other side that adds up to the booking's amount, e.g. the four flights for a
 * refund transfer. Otherwise one booking on the other side that is larger, together with bookings on the same side
 * that make up the difference, e.g. the refund and the other three flights when the link is started from one
 * flight. Bookings of one counterparty are tried before mixed ones, and bookings closer in time before others.
 */
public final class RefundMatcher {

    static final int MAX_SUBSET_CANDIDATES = 30;
    static final int MAX_LARGER_COUNTERPARTS = 10;
    private static final int MAX_STEPS = 200_000;

    private RefundMatcher() {
    }

    /**
     * @param booking    the booking the link is started from
     * @param candidates other unlinked bookings around its date, of both signs
     * @return ids of the suggested bookings, empty when no exact match was found
     */
    public static List<Long> suggest(final RefundItem booking, final List<RefundItem> candidates) {
        final Comparator<RefundItem> closest = RefundMatcher.closestTo(booking);
        final List<RefundItem> opposite = candidates.stream()
                .filter(candidate -> candidate.amount().signum() == -booking.amount().signum())
                .sorted(closest)
                .toList();
        final List<RefundItem> same = candidates.stream()
                .filter(candidate -> candidate.amount().signum() == booking.amount().signum())
                .filter(candidate -> candidate.id() != booking.id())
                .sorted(closest)
                .toList();
        final BigDecimal target = booking.amount().abs();
        return RefundMatcher.subset(opposite, target)
                .or(() -> opposite.stream()
                        .filter(counterpart -> counterpart.amount().abs().compareTo(target) > 0)
                        .limit(MAX_LARGER_COUNTERPARTS)
                        .map(counterpart -> RefundMatcher
                                .subset(same, counterpart.amount().abs().subtract(target))
                                .map(rest -> Stream.concat(Stream.of(counterpart), rest.stream()).toList()))
                        .flatMap(Optional::stream)
                        .findFirst())
                .map(items -> items.stream().map(RefundItem::id).toList())
                .orElse(List.of());
    }

    /**
     * Bookings adding up exactly to the target: per counterparty first, then across all candidates.
     */
    static Optional<List<RefundItem>> subset(final List<RefundItem> candidates, final BigDecimal target) {
        final Map<String, List<RefundItem>> byCounterparty = candidates.stream()
                .filter(candidate -> candidate.counterparty().isPresent())
                .collect(Collectors.groupingBy(candidate -> candidate.counterparty().orElseThrow()
                        .strip().toLowerCase(Locale.ROOT)));
        return Stream.concat(byCounterparty.values().stream()
                                .sorted(Comparator.comparingInt(List::size)),
                        Stream.of(candidates))
                .map(group -> RefundMatcher.exactSubset(group, target))
                .flatMap(Optional::stream)
                .findFirst();
    }

    /**
     * Depth-first search in cents over the closest candidates, largest amounts first, bounded in steps.
     */
    private static Optional<List<RefundItem>> exactSubset(final Collection<RefundItem> candidates,
            final BigDecimal target) {
        final long goal = RefundMatcher.cents(target);
        final List<RefundItem> items = candidates.stream()
                .limit(MAX_SUBSET_CANDIDATES)
                .sorted(Comparator.comparing((RefundItem item) -> item.amount().abs()).reversed())
                .toList();
        final long[] amounts = items.stream().mapToLong(item -> RefundMatcher.cents(item.amount().abs())).toArray();
        final long[] suffix = new long[amounts.length + 1];
        for (int index = amounts.length - 1; index >= 0; index--) {
            suffix[index] = suffix[index + 1] + amounts[index];
        }
        final Search search = new Search(amounts, suffix);
        return Optional.of(goal)
                .filter(value -> value > 0)
                .filter(value -> search.find(0, value, new ArrayList<>()))
                .map(value -> search.chosen().stream().map(items::get).toList());
    }

    private static long cents(final BigDecimal amount) {
        return amount.movePointRight(2).longValue();
    }

    private static Comparator<RefundItem> closestTo(final RefundItem booking) {
        final Function<RefundItem, Long> distance = candidate -> Math.abs(
                ChronoUnit.DAYS.between(booking.date(), candidate.date()));
        return Comparator.comparing(distance).thenComparingLong(RefundItem::id);
    }

    /**
     * Backtracking state of one subset search.
     */
    private static final class Search {

        private final long[] amounts;
        private final long[] suffix;
        private List<Integer> result = List.of();
        private int steps;

        Search(final long[] amounts, final long[] suffix) {
            this.amounts = amounts;
            this.suffix = suffix;
        }

        boolean find(final int start, final long remaining, final List<Integer> path) {
            this.steps++;
            if (remaining == 0) {
                this.result = List.copyOf(path);
                return true;
            }
            if (start >= this.amounts.length || this.suffix[start] < remaining || this.steps > MAX_STEPS) {
                return false;
            }
            for (int index = start; index < this.amounts.length; index++) {
                if (this.amounts[index] <= remaining) {
                    path.add(index);
                    if (this.find(index + 1, remaining - this.amounts[index], path)) {
                        return true;
                    }
                    path.remove(path.size() - 1);
                }
            }
            return false;
        }

        List<Integer> chosen() {
            return this.result;
        }
    }
}
