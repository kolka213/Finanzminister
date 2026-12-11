package de.schwabe.finanzminister.portfolio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Covers how trades of one security add up to a holding: full, partial and repeated sales, fractional savings
 * plan shares, sales of shares bought before the export window, same-day trades and the valuation price.
 */
class HoldingCalculatorTest {

    private static final String ISIN = "IE0TESTETF01";
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 30);

    private final HoldingCalculator calculator = new HoldingCalculator();

    @Test
    void noTradesHoldNothing() {
        assertTrue(this.holding(List.of(), List.of()).isEmpty());
    }

    @Test
    void singleBuyIsHeldAtItsExecutionPrice() {
        final Holding holding = this.holding(List.of(buy("2026-01-05", "10", "-501.00", "50")), List.of())
                .orElseThrow();
        assertEquals(0, new BigDecimal("10").compareTo(holding.quantity()));
        assertEquals(new BigDecimal("501.00"), holding.netInvested());
        assertEquals(new BigDecimal("50"), holding.price());
        assertEquals(PriceSource.TRADE, holding.priceSource());
        assertEquals(LocalDate.of(2026, 1, 5), holding.priceDate());
        assertEquals(new BigDecimal("500.00"), holding.value());
        assertEquals(new BigDecimal("-1.00"), holding.gain());
        assertEquals("Test ETF", holding.name());
        assertEquals(ISIN, holding.isin());
    }

    @Test
    void fullSaleClosesThePosition() {
        assertTrue(this.holding(List.of(
                buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-03-10", "10", "600.00", "60")), List.of()).isEmpty());
    }

    @Test
    void severalPartialSalesThatAddUpToEverythingCloseThePosition() {
        assertTrue(this.holding(List.of(
                buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-02-10", "3", "165.00", "55"),
                sell("2026-03-10", "7", "420.00", "60")), List.of()).isEmpty());
    }

    @Test
    void partialSaleKeepsTheRestAndCountsTheProceeds() {
        final Holding holding = this.holding(List.of(
                buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-03-10", "4", "240.00", "60")), List.of()).orElseThrow();
        assertEquals(0, new BigDecimal("6").compareTo(holding.quantity()));
        assertEquals(new BigDecimal("260.00"), holding.netInvested());
        assertEquals(new BigDecimal("360.00"), holding.value());
        assertEquals(new BigDecimal("100.00"), holding.gain());
    }

    @Test
    void fractionalSavingsPlanSharesSoldCompletelyLeaveNothing() {
        assertTrue(this.holding(List.of(
                buy("2026-01-02", "0.346021", "-25.00", "72.25"),
                buy("2026-02-02", "0.339213", "-25.00", "73.70"),
                buy("2026-03-02", "0.331126", "-25.00", "75.50"),
                sell("2026-04-10", "1.016360", "78.00", "76.75")), List.of()).isEmpty());
    }

    @Test
    void roundingResidueBelowTheThresholdCountsAsSoldOut() {
        assertTrue(this.holding(List.of(
                buy("2026-01-02", "1.000050", "-50.00", "50"),
                sell("2026-04-10", "1", "60.00", "60")), List.of()).isEmpty());
    }

    @Test
    void remainderAboveTheThresholdIsStillHeld() {
        final Holding holding = this.holding(List.of(
                buy("2026-01-02", "1.5", "-75.00", "50"),
                sell("2026-04-10", "1.499", "89.94", "60")), List.of()).orElseThrow();
        assertEquals(0, new BigDecimal("0.001").compareTo(holding.quantity()));
    }

    @Test
    void saleOfSharesBoughtBeforeTheExportClosesThePosition() {
        assertTrue(this.holding(List.of(
                buy("2026-01-05", "2", "-100.00", "50"),
                sell("2026-03-10", "10", "600.00", "60")), List.of()).isEmpty());
    }

    @Test
    void saleWithoutAnyPurchaseHoldsNothing() {
        assertTrue(this.holding(List.of(sell("2026-03-10", "5", "300.00", "60")), List.of()).isEmpty());
    }

    @Test
    void purchaseAfterAnOversoldPositionStartsFromZero() {
        final Holding holding = this.holding(List.of(
                sell("2026-02-10", "10", "600.00", "60"),
                buy("2026-03-10", "3", "-150.00", "50")), List.of()).orElseThrow();
        assertEquals(0, new BigDecimal("3").compareTo(holding.quantity()));
        assertEquals(new BigDecimal("150.00"), holding.netInvested());
    }

    @Test
    void rebuyAfterFullSaleOnlyCountsTheNewPurchase() {
        final Holding holding = this.holding(List.of(
                buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-02-10", "10", "800.00", "80"),
                buy("2026-03-10", "2", "-140.00", "70")), List.of()).orElseThrow();
        assertEquals(0, new BigDecimal("2").compareTo(holding.quantity()));
        assertEquals(new BigDecimal("140.00"), holding.netInvested());
        assertEquals(new BigDecimal("0.00"), holding.gain());
    }

    @Test
    void sameDayBuyAndSellCloseThePositionWhateverTheOrder() {
        assertTrue(this.holding(List.of(
                sell("2026-03-10", "5", "260.00", "52"),
                buy("2026-03-10", "5", "-250.00", "50")), List.of()).isEmpty());
    }

    @Test
    void salesAfterTheDayAreNotYetCounted() {
        final List<SecurityTrade> trades = List.of(
                buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-03-10", "10", "600.00", "60"));
        final Holding february = this.calculator.holding(ISIN, trades, List.of(), LocalDate.of(2026, 2, 28))
                .orElseThrow();
        assertEquals(0, new BigDecimal("10").compareTo(february.quantity()));
        assertTrue(this.calculator.holding(ISIN, trades, List.of(), LocalDate.of(2026, 3, 31)).isEmpty());
    }

    @Test
    void savingsPlanBuysAddUp() {
        final Holding holding = this.holding(List.of(
                buy("2026-01-02", "0.5", "-25.00", "50"),
                buy("2026-02-02", "0.25", "-25.00", "100")), List.of()).orElseThrow();
        assertEquals(0, new BigDecimal("0.75").compareTo(holding.quantity()));
        assertEquals(new BigDecimal("50.00"), holding.netInvested());
        assertEquals(new BigDecimal("75.00"), holding.value());
    }

    @Test
    void newerManualPriceWins() {
        final Holding holding = this.holding(List.of(buy("2026-01-05", "10", "-500.00", "50")),
                List.of(manual("2026-04-15", "80"))).orElseThrow();
        assertEquals(new BigDecimal("80"), holding.price());
        assertEquals(PriceSource.MANUAL, holding.priceSource());
        assertEquals(new BigDecimal("800.00"), holding.value());
    }

    @Test
    void manualPriceWinsOnTheSameDayButNotWhenOlder() {
        final List<SecurityTrade> trades = List.of(buy("2026-04-15", "10", "-500.00", "50"));
        assertEquals(PriceSource.MANUAL,
                this.holding(trades, List.of(manual("2026-04-15", "55"))).orElseThrow().priceSource());
        assertEquals(PriceSource.TRADE,
                this.holding(trades, List.of(manual("2026-04-14", "55"))).orElseThrow().priceSource());
    }

    @Test
    void marketPriceBeatsTheTradePriceButNotTheUsersPriceOfTheSameDay() {
        final List<SecurityTrade> trades = List.of(buy("2026-04-15", "10", "-500.00", "50"));
        assertEquals(PriceSource.MARKET,
                this.holding(trades, List.of(market("2026-04-15", "52"))).orElseThrow().priceSource());
        assertEquals(PriceSource.MANUAL, this.holding(trades,
                List.of(market("2026-04-15", "52"), manual("2026-04-15", "55"))).orElseThrow().priceSource());
        assertEquals(PriceSource.MARKET, this.holding(trades,
                List.of(market("2026-04-16", "52"), manual("2026-04-15", "55"))).orElseThrow().priceSource());
    }

    @Test
    void positionIsHeldUntilSoldOut() {
        final List<SecurityTrade> trades = List.of(buy("2026-01-05", "10", "-500.00", "50"),
                sell("2026-03-10", "10", "600.00", "60"));
        assertTrue(this.calculator.isHeld(trades, LocalDate.of(2026, 3, 9)));
        assertFalse(this.calculator.isHeld(trades, LocalDate.of(2026, 3, 10)));
        assertFalse(this.calculator.isHeld(List.of(), TODAY));
    }

    @Test
    void manualPriceAfterTheDayIsIgnored() {
        final Holding holding = this.calculator.holding(ISIN, List.of(buy("2026-01-05", "10", "-500.00", "50")),
                List.of(manual("2026-04-15", "80")), LocalDate.of(2026, 2, 28)).orElseThrow();
        assertEquals(PriceSource.TRADE, holding.priceSource());
    }

    @Test
    void holdingWithoutAnyPriceIsLeftOut() {
        assertTrue(this.holding(List.of(trade("2026-01-05", "10", "-500.00", null)), List.of()).isEmpty());
    }

    @Test
    void manualPriceValuatesTradesWithoutExecutionPrice() {
        assertEquals(new BigDecimal("600.00"), this.holding(List.of(trade("2026-01-05", "10", "-500.00", null)),
                List.of(manual("2026-01-06", "60"))).orElseThrow().value());
    }

    @Test
    void latestNameIsShown() {
        final Holding holding = this.holding(List.of(
                new SecurityTrade(ISIN, "Old Name", LocalDate.of(2026, 1, 5), BigDecimal.ONE,
                        new BigDecimal("-50.00"), new BigDecimal("50")),
                buy("2026-02-05", "1", "-50.00", "50")), List.of()).orElseThrow();
        assertEquals("Test ETF", holding.name());
    }

    private Optional<Holding> holding(final List<SecurityTrade> trades, final List<PricePoint> prices) {
        return this.calculator.holding(ISIN, trades, prices, TODAY);
    }

    private static SecurityTrade buy(final String date, final String quantity, final String amount,
            final String price) {
        return trade(date, quantity, amount, price);
    }

    private static SecurityTrade sell(final String date, final String quantity, final String amount,
            final String price) {
        return trade(date, "-" + quantity, amount, price);
    }

    private static SecurityTrade trade(final String date, final String quantity, final String amount,
            final String price) {
        return new SecurityTrade(ISIN, "Test ETF", LocalDate.parse(date), new BigDecimal(quantity),
                new BigDecimal(amount), Optional.ofNullable(price).map(BigDecimal::new).orElse(null));
    }

    private static PricePoint market(final String date, final String price) {
        return new PricePoint(LocalDate.parse(date), new BigDecimal(price), PriceSource.MARKET);
    }

    private static PricePoint manual(final String date, final String price) {
        return new PricePoint(LocalDate.parse(date), new BigDecimal(price), PriceSource.MANUAL);
    }
}
