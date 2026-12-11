package de.schwabe.finanzminister.portfolio;

/**
 * Where the price valuating a holding comes from. On the same day a later constant wins over an earlier one.
 */
public enum PriceSource {
    /** Execution price of the latest trade. */
    TRADE,
    /** Closing price fetched from the user's market data provider. */
    MARKET,
    /** Price entered by the user. */
    MANUAL
}
