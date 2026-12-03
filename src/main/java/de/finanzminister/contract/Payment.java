package de.finanzminister.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Schlanke Sicht auf eine Abbuchung für die Vertragserkennung.
 */
public record Payment(Long bookingId, LocalDate date, BigDecimal amount, String counterpartyName,
        String counterpartyIban, String purpose, String creditorId, String mandateReference, Long categoryId) {

    public Optional<String> counterpartyNameOptional() {
        return Optional.ofNullable(this.counterpartyName).map(String::strip).filter(name -> !name.isEmpty());
    }

    public Optional<String> purposeOptional() {
        return Optional.ofNullable(this.purpose);
    }

    public Optional<String> creditorIdOptional() {
        return Optional.ofNullable(this.creditorId).filter(id -> !id.isBlank());
    }

    public Optional<String> mandateReferenceOptional() {
        return Optional.ofNullable(this.mandateReference).filter(reference -> !reference.isBlank());
    }

    public Optional<Long> categoryIdOptional() {
        return Optional.ofNullable(this.categoryId);
    }
}
