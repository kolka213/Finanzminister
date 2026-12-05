package de.schwabe.finanzminister.portfolio;

/**
 * Where the price valuating a holding comes from.
 */
public enum PriceSource {
    /** Execution price of the latest trade. */
    TRADE,
    /** Price entered by the user. */
    MANUAL
}
