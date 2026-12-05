package de.schwabe.finanzminister.forecast;

/**
 * Source of an expected payment in the forecast.
 */
public enum ForecastEntryKind {
    /** Debit of a detected contract. */
    CONTRACT,
    /** Recurring income such as a salary. */
    INCOME
}
