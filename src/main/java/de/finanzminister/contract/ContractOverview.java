package de.finanzminister.contract;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param monthlyFixedCosts Summe der Monatskosten aller aktiven, nicht ausgeblendeten Verträge
 */
public record ContractOverview(List<ContractDto> contracts, BigDecimal monthlyFixedCosts) {
}
