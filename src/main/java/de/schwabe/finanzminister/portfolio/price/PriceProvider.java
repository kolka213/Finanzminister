package de.schwabe.finanzminister.portfolio.price;

import java.util.Optional;

/**
 * A market data provider. Implementations are CDI beans; {@link PriceRefreshService} picks the one matching the
 * user's {@link PriceProviderType}. Every method call may cost one call of the user's daily API limit.
 *
 * @see EodhdPriceProvider
 */
public interface PriceProvider {

    PriceProviderType type();

    /**
     * Looks up the provider's euro listing of a security.
     *
     * @return empty if the provider has no euro listing of the ISIN
     * @throws PriceProviderException if the call failed
     */
    Optional<SymbolMatch> resolve(String isin, String apiKey);

    /**
     * The latest closing price of a symbol returned by {@link #resolve}.
     *
     * @return empty if the provider has no recent price
     * @throws PriceProviderException if the call failed
     */
    Optional<Quote> latestQuote(String symbol, String apiKey);
}
