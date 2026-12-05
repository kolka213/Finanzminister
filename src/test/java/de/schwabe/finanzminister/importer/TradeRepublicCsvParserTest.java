package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
}
