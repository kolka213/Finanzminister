package de.schwabe.finanzminister.portfolio.price;

import java.util.Optional;

/**
 * The provider's symbol of a security and, if the lookup already returned one, its latest closing price.
 */
public record SymbolMatch(String symbol, Optional<Quote> quote) {
}
