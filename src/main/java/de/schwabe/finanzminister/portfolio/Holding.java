package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Current position in one security.
 *
 * @param netInvested money put in minus money taken out by sales, including fees and taxes, since the position was
 *                    last opened (a full sale starts it from zero again)
 * @param gain        value minus net invested, so it includes realized gains of partial sales
 */
public record Holding(String isin, String name, BigDecimal quantity, BigDecimal netInvested, BigDecimal price,
        LocalDate priceDate, PriceSource priceSource, BigDecimal value, BigDecimal gain) {
}
