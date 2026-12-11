package de.schwabe.finanzminister.portfolio.price;

import org.jetbrains.annotations.Nullable;

/**
 * Outcome of a price refresh.
 *
 * @param updated   holdings that got a new market price
 * @param notFound  holdings the provider has no euro price for
 * @param remaining holdings left for a later refresh because the call budget was used up or the refresh stopped
 * @param error     why the refresh stopped early, if it did
 */
public record PriceRefreshResult(int updated, int notFound, int remaining, @Nullable PriceRefreshError error) {
}
