package de.schwabe.finanzminister.portfolio.price;

/**
 * Why a price refresh stopped before all holdings were updated.
 */
public enum PriceRefreshError {
    /** The provider rejected the API key. */
    INVALID_KEY,
    /** The daily call limit of the API key is used up. */
    LIMIT_REACHED,
    /** The provider could not be reached or answered with an error. */
    UNAVAILABLE
}
