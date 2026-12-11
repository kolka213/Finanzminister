package de.schwabe.finanzminister.portfolio.price;

import java.time.OffsetDateTime;
import org.jetbrains.annotations.Nullable;

/**
 * The user's market data provider, without the API key.
 *
 * @param provider      null if none is configured
 * @param keyHint       the last characters of the API key, to recognize it
 * @param lastRefreshAt when prices were last fetched
 * @param lastError     why the last refresh stopped early, if it did
 */
public record PriceProviderStatus(@Nullable PriceProviderType provider, @Nullable String keyHint,
        @Nullable OffsetDateTime lastRefreshAt, @Nullable PriceRefreshError lastError) {

    static final PriceProviderStatus NONE = new PriceProviderStatus(null, null, null, null);
}
