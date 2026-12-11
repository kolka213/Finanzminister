package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Calculates the position in one security on a day from its trades and prices.
 *
 * <p>The trades are replayed by date. A sale that leaves (almost) nothing closes the position: the
 * quantity and the net invested amount start from zero again, so a position that was sold completely and
 * bought again later only counts the new purchases. A sale can never drive the quantity below zero; this
 * happens when shares were bought before the first exported trade, and such a sale closes the position too.
 */
final class HoldingCalculator {

    /**
     * Quantities up to this many shares count as nothing left (rounding residues of fractional shares).
     */
    static final BigDecimal DUST = new BigDecimal("0.0001");

    private static final int MONEY_SCALE = 2;

    /**
     * The position in one security on a day; empty if nothing was held then (no trades yet or sold out) or no
     * price is known.
     *
     * @param trades the security's trades; within a day, buys are replayed before sells, since the export does
     *               not tell the time and a sale cannot come before the purchase of its shares
     * @param prices the user's own and fetched market prices of the security
     */
    Optional<Holding> holding(final String isin, final List<SecurityTrade> trades, final List<PricePoint> prices,
            final LocalDate date) {
        final List<SecurityTrade> tradesUntil = this.tradesUntil(trades, date);
        return Optional.of(this.position(tradesUntil))
                .filter(Position::isOpen)
                .flatMap(open -> this.latestPrice(tradesUntil, prices, date)
                        .map(price -> {
                            final BigDecimal value = open.quantity().multiply(price.price())
                                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
                            return new Holding(isin, tradesUntil.getLast().name(), open.quantity(),
                                    open.netInvested(), price.price(), price.date(), price.source(), value,
                                    value.subtract(open.netInvested()));
                        }));
    }

    /**
     * Whether any shares of the security are held on the day.
     */
    boolean isHeld(final List<SecurityTrade> trades, final LocalDate date) {
        return this.position(this.tradesUntil(trades, date)).isOpen();
    }

    private List<SecurityTrade> tradesUntil(final List<SecurityTrade> trades, final LocalDate date) {
        return trades.stream()
                .filter(trade -> !trade.date().isAfter(date))
                .sorted(Comparator.comparing(SecurityTrade::date)
                        .thenComparing(trade -> trade.quantity().signum(), Comparator.reverseOrder()))
                .toList();
    }

    private Position position(final List<SecurityTrade> tradesUntil) {
        return tradesUntil.stream().reduce(Position.EMPTY, Position::apply, (first, second) -> {
            throw new UnsupportedOperationException("trades are replayed sequentially");
        });
    }

    /**
     * The newest price on or before the day; on the same day the user's price wins over a
     * market price, which wins over the execution price.
     */
    private Optional<PricePoint> latestPrice(final List<SecurityTrade> trades, final List<PricePoint> prices,
            final LocalDate date) {
        final Stream<PricePoint> tradePrices = trades.stream()
                .flatMap(trade -> trade.unitPriceOptional().stream()
                        .map(price -> new PricePoint(trade.date(), price, PriceSource.TRADE)));
        final Stream<PricePoint> manualPrices = prices.stream()
                .filter(price -> !price.date().isAfter(date));
        return Stream.concat(tradePrices, manualPrices)
                .max(Comparator.comparing(PricePoint::date).thenComparing(PricePoint::source));
    }

    /**
     * Shares held and money put in minus money taken out since the position was last opened.
     */
    private record Position(BigDecimal quantity, BigDecimal netInvested) {

        static final Position EMPTY = new Position(BigDecimal.ZERO, BigDecimal.ZERO);

        Position apply(final SecurityTrade trade) {
            final BigDecimal remaining = this.quantity().add(trade.quantity());
            return Optional.of(remaining)
                    .filter(quantity -> trade.quantity().signum() >= 0 || quantity.compareTo(DUST) > 0)
                    .map(quantity -> new Position(quantity, this.netInvested().subtract(trade.amount())))
                    .orElse(EMPTY);
        }

        boolean isOpen() {
            return this.quantity().compareTo(DUST) > 0;
        }
    }
}
