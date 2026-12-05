package de.schwabe.finanzminister.contract;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param monthlyFixedCosts sum of the monthly costs of all active, non-hidden contracts
 */
public record ContractOverview(List<ContractDto> contracts, BigDecimal monthlyFixedCosts) {
}
