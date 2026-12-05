package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.util.List;

public record Portfolio(List<Holding> holdings, BigDecimal value, BigDecimal netInvested, BigDecimal gain) {
}
