package de.schwabe.finanzminister.portfolio.price;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.testsupport.EodhdStub;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs against {@link EodhdStub}, never the real API.
 */
class EodhdPriceProviderTest {

    private static final String KEY = "test-key-1234";
    private static final LocalDate CLOSE_DATE = LocalDate.parse(EodhdStub.CLOSE_DATE);

    private static EodhdStub stub;
    private static EodhdPriceProvider provider;

    @BeforeAll
    static void startStub() {
        stub = EodhdStub.start();
        provider = new EodhdPriceProvider(stub.url(), JsonMapper.builder().build(),
                Clock.fixed(CLOSE_DATE.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @AfterAll
    static void stopStub() {
        stub.close();
    }

    @Test
    void prefersTheXetraEuroListingAndUsesItsPreviousClose() {
        final SymbolMatch match = provider.resolve(EodhdStub.ETF_ISIN, KEY).orElseThrow();
        assertEquals("TETF.XETRA", match.symbol());
        assertEquals(Optional.of(new Quote(CLOSE_DATE, new BigDecimal(EodhdStub.ETF_CLOSE))), match.quote());
    }

    @Test
    void listingWithoutPriceNeedsTheEndOfDayCall() {
        final SymbolMatch match = provider.resolve(EodhdStub.STOCK_ISIN, KEY).orElseThrow();
        assertEquals("TSA.XETRA", match.symbol());
        assertTrue(match.quote().isEmpty());
        assertEquals(Optional.of(new Quote(CLOSE_DATE, new BigDecimal(EodhdStub.STOCK_CLOSE))),
                provider.latestQuote(match.symbol(), KEY));
    }

    @Test
    void unknownSecurityIsEmpty() {
        assertTrue(provider.resolve("US0000000004", KEY).isEmpty());
        assertTrue(provider.latestQuote("NOPE.XETRA", KEY).isEmpty());
    }

    @Test
    void sendsTheKeyAndAsksOnlyForRecentEndOfDayPrices() {
        provider.latestQuote("TSA.XETRA", KEY);
        assertTrue(stub.requests().contains("/eod/TSA.XETRA"));
    }

    @Test
    void rejectedKeyAndUsedUpLimitStopWithoutLeakingTheKey() {
        final PriceProviderException invalid = assertThrows(PriceProviderException.class,
                () -> provider.resolve(EodhdStub.ETF_ISIN, EodhdStub.INVALID_KEY));
        assertEquals(PriceRefreshError.INVALID_KEY, invalid.getError());
        assertFalse(invalid.getMessage().contains(EodhdStub.INVALID_KEY));

        final PriceProviderException exhausted = assertThrows(PriceProviderException.class,
                () -> provider.latestQuote("TSA.XETRA", EodhdStub.EXHAUSTED_KEY));
        assertEquals(PriceRefreshError.LIMIT_REACHED, exhausted.getError());
        assertFalse(exhausted.getMessage().contains(EodhdStub.EXHAUSTED_KEY));
    }

    @Test
    void unreachableProviderIsUnavailable() {
        final EodhdPriceProvider offline = new EodhdPriceProvider("http://127.0.0.1:1/api",
                JsonMapper.builder().build(), Clock.systemUTC());
        final PriceProviderException error = assertThrows(PriceProviderException.class,
                () -> offline.resolve(EodhdStub.ETF_ISIN, KEY));
        assertEquals(PriceRefreshError.UNAVAILABLE, error.getError());
        assertFalse(error.getMessage().contains(KEY));
    }
}
