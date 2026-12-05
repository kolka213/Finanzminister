package de.schwabe.finanzminister.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RuleSuggestionTest {

    @Test
    void usesMerchantForPayPal() {
        final Booking booking = this.booking("PayPal Europe S.a.r.l. et Cie S.C.A",
                "1054/PP.0000.PP/. JetBrains s.r.o., Ihr Einkauf bei JetBrains s.r.o. ");
        final RuleSuggestion suggestion = RuleSuggestion.forBooking(booking).orElseThrow();
        assertEquals(RuleField.PURPOSE, suggestion.field());
        assertEquals(MatchType.CONTAINS, suggestion.matchType());
        assertEquals("Ihr Einkauf bei JetBrains s.r.o.", suggestion.pattern());
    }

    @Test
    void usesCounterpartyOtherwise() {
        final Booking booking = this.booking("Ferienhaus Muster GbR", "Haus 1");
        final RuleSuggestion suggestion = RuleSuggestion.forBooking(booking).orElseThrow();
        assertEquals(RuleField.COUNTERPARTY_NAME, suggestion.field());
        assertEquals(MatchType.EQUALS, suggestion.matchType());
        assertEquals("Ferienhaus Muster GbR", suggestion.pattern());
    }

    @Test
    void suggestsNothingWithoutCounterparty() {
        assertTrue(RuleSuggestion.forBooking(this.booking(null, "Entgelt")).isEmpty());
    }

    private Booking booking(final String counterparty, final String purpose) {
        final Booking booking = new Booking(null, LocalDate.of(2026, 1, 1), BigDecimal.ONE, BookingStatus.BOOKED, "x");
        booking.setCounterpartyName(counterparty);
        booking.setPurpose(purpose);
        return booking;
    }
}
