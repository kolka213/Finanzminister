package de.finanzminister.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Ein erkannter wiederkehrender Zahlungsstrom.
 */
public record ContractCandidate(String key, String name, BillingInterval interval, BigDecimal expectedAmount,
        LocalDate firstSeen, LocalDate lastSeen, List<Long> bookingIds, Optional<Long> categoryId,
        Optional<String> counterpartyName, Optional<String> creditorId, Optional<String> mandateReference) {
}
