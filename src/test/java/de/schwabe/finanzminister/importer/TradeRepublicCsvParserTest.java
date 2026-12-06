package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TradeRepublicCsvParserTest {

    private Map<String, ParsedBooking> byId;

    @BeforeEach
    void parse() {
        final List<ParsedBooking> bookings = new TradeRepublicCsvParser()
                .parse(this.getClass().getResourceAsStream("/import/trade-republic.csv"));
        this.byId = bookings.stream().collect(Collectors.toMap(ParsedBooking::externalId, Function.identity()));
    }

    @Test
    void parsesAllRows() {
        assertEquals(8, this.byId.size());
    }

    @Test
    void roundsInterestToCents() {
        assertEquals(new BigDecimal("0.17"), this.byId.get("tr-0001").amount());
        assertEquals("INTEREST_PAYMENT", this.byId.get("tr-0001").bookingText());
    }

    @Test
    void extractsTopUpIban() {
        final ParsedBooking topUp = this.byId.get("tr-0002");
        assertEquals("DE27100777770209299700", topUp.counterpartyIban());
        assertNull(topUp.counterpartyName());
    }

    @Test
    void includesFeesAndTaxesInTrades() {
        assertEquals(new BigDecimal("-500.00"), this.byId.get("tr-0003").amount());
        assertEquals(new BigDecimal("-85.52"), this.byId.get("tr-0004").amount());
        assertEquals(new BigDecimal("1365.16"), this.byId.get("tr-0005").amount());
        assertEquals("All-World ETF", this.byId.get("tr-0005").counterpartyName());
    }

    @Test
    void extractsSecurityTrades() {
        final ParsedBooking.SecurityTrade savingsPlan = this.byId.get("tr-0003").securityTradeOptional().orElseThrow();
        assertEquals("IE00BK5BQT80", savingsPlan.isin());
        assertEquals("All-World ETF", savingsPlan.name());
        assertEquals(new BigDecimal("3.5"), savingsPlan.quantity());
        assertEquals(new BigDecimal("142.857143"), savingsPlan.unitPrice());
        assertEquals(new BigDecimal("-10"), this.byId.get("tr-0005").securityTradeOptional().orElseThrow().quantity());
        assertTrue(this.byId.get("tr-0001").securityTradeOptional().isEmpty());
        assertTrue(this.byId.get("tr-0007").securityTradeOptional().isEmpty());
    }

    @Test
    void extractsTransferCounterparty() {
        final ParsedBooking transfer = this.byId.get("tr-0006");
        assertEquals("Erika Musterfrau", transfer.counterpartyName());
        assertEquals("DE12500105170648489890", transfer.counterpartyIban());
    }

    @Test
    void readsCardMerchantAndMcc() {
        final ParsedBooking card = this.byId.get("tr-0007");
        assertEquals("Supermarkt Muster", card.counterpartyName());
        assertEquals("5411", card.mccCode());
    }

    @Test
    void keepsAllDecimalsOfFractionalShares() {
        final ParsedBooking.SecurityTrade savingsPlan = this.trades().get("tt-0001").securityTradeOptional()
                .orElseThrow();
        assertEquals(new BigDecimal("0.346021"), savingsPlan.quantity());
        assertEquals(new BigDecimal("72.250431"), savingsPlan.unitPrice());
    }

    @Test
    void roundsSharesToSixDecimals() {
        assertEquals(new BigDecimal("1.123457"),
                this.trades().get("tt-0008").securityTradeOptional().orElseThrow().quantity());
    }

    @Test
    void sellIsNegativeWhateverSignTheExportGivesTheShares() {
        final Map<String, ParsedBooking> trades = this.trades();
        final ParsedBooking.SecurityTrade negativeShares = trades.get("tt-0002").securityTradeOptional()
                .orElseThrow();
        assertEquals(new BigDecimal("-1.5"), negativeShares.quantity());
        assertEquals(new BigDecimal("80.00"), negativeShares.unitPrice());
        final ParsedBooking.SecurityTrade positiveShares = trades.get("tt-0003").securityTradeOptional()
                .orElseThrow();
        assertEquals(new BigDecimal("-2"), positiveShares.quantity());
        assertEquals(new BigDecimal("100.00"), positiveShares.unitPrice());
    }

    @Test
    void readsQuantityWithDecimalCommaFromTheDescription() {
        final ParsedBooking.SecurityTrade trade = this.trades().get("tt-0004").securityTradeOptional()
                .orElseThrow();
        assertEquals(new BigDecimal("0.5"), trade.quantity());
        assertEquals(new BigDecimal("100.000000"), trade.unitPrice());
    }

    @Test
    void ignoresTradesWithoutQuantityIsinOrTradingCategory() {
        final Map<String, ParsedBooking> trades = this.trades();
        assertTrue(trades.get("tt-0005").securityTradeOptional().isEmpty());
        assertTrue(trades.get("tt-0006").securityTradeOptional().isEmpty());
        assertTrue(trades.get("tt-0007").securityTradeOptional().isEmpty());
        assertEquals(new BigDecimal("-50.00"), trades.get("tt-0005").amount());
    }

    private Map<String, ParsedBooking> trades() {
        return new TradeRepublicCsvParser()
                .parse(this.getClass().getResourceAsStream("/import/trade-republic-trades.csv")).stream()
                .collect(Collectors.toMap(ParsedBooking::externalId, Function.identity()));
    }
}
