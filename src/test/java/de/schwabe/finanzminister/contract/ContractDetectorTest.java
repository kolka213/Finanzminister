package de.schwabe.finanzminister.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContractDetectorTest {

    private final ContractDetector detector = new ContractDetector();
    private long nextId = 1;

    @Test
    void detectsMonthlyDirectDebitWithVaryingAmounts() {
        final List<Payment> payments = List.of(
                this.debit("2026-09-15", "-46.27", "Stadtwerke", "DE49ZZZ1", "M1"),
                this.debit("2026-10-15", "-56.88", "Stadtwerke", "DE49ZZZ1", "M1"),
                this.debit("2026-11-16", "-52.16", "Stadtwerke", "DE49ZZZ1", "M1"));
        final List<ContractCandidate> candidates = this.detector.detect(payments);
        assertEquals(1, candidates.size());
        final ContractCandidate contract = candidates.get(0);
        assertEquals(BillingInterval.MONTHLY, contract.interval());
        assertEquals(new BigDecimal("52.16"), contract.expectedAmount());
        assertEquals(LocalDate.parse("2026-11-16"), contract.lastSeen());
        assertEquals("Stadtwerke", contract.name());
    }

    @Test
    void groupsPayPalByMerchant() {
        final List<Payment> payments = new ArrayList<>();
        for (final String date : List.of("2026-07-17", "2026-08-17", "2026-09-17", "2026-10-17")) {
            payments.add(this.payment(date, "-1.99", "PayPal Europe S.a.r.l.",
                    "1053/. Apple Services, Ihr Einkauf bei Apple Services ", "LU96ZZZ", "PP"));
        }
        payments.add(this.payment("2026-08-01", "-334.95", "PayPal Europe S.a.r.l.",
                "1054/. Norma24, Ihr Einkauf bei Norma24 ", "LU96ZZZ", "PP"));
        final List<ContractCandidate> candidates = this.detector.detect(payments);
        assertEquals(1, candidates.size());
        assertEquals("Apple Services", candidates.get(0).name());
        assertEquals(4, candidates.get(0).bookingIds().size());
    }

    @Test
    void ignoresIrregularShopping() {
        final List<Payment> payments = List.of(
                this.payment("2026-09-02", "-12.40", "Supermarkt", null, null, null),
                this.payment("2026-09-05", "-87.10", "Supermarkt", null, null, null),
                this.payment("2026-10-20", "-5.99", "Supermarkt", null, null, null),
                this.payment("2026-10-21", "-44.00", "Supermarkt", null, null, null));
        assertTrue(this.detector.detect(payments).isEmpty());
    }

    @Test
    void requiresStableAmountWithoutMandate() {
        final List<Payment> payments = List.of(
                this.payment("2026-08-01", "-10.00", "Bäcker", null, null, null),
                this.payment("2026-09-01", "-30.00", "Bäcker", null, null, null),
                this.payment("2026-10-01", "-12.00", "Bäcker", null, null, null));
        assertTrue(this.detector.detect(payments).isEmpty());
    }

    @Test
    void detectsYearlyCardPaymentWithStableAmount() {
        final List<Payment> payments = List.of(
                this.payment("2024-03-10", "-49.00", "Cloud Speicher", null, null, null),
                this.payment("2025-03-11", "-49.00", "Cloud Speicher", null, null, null),
                this.payment("2026-03-10", "-49.00", "Cloud Speicher", null, null, null));
        final List<ContractCandidate> candidates = this.detector.detect(payments);
        assertEquals(BillingInterval.YEARLY, candidates.get(0).interval());
    }

    @Test
    void needsAtLeastThreePayments() {
        final List<Payment> payments = List.of(
                this.debit("2026-09-15", "-10.00", "Zeitung", "DE1", "M"),
                this.debit("2026-10-15", "-10.00", "Zeitung", "DE1", "M"));
        assertTrue(this.detector.detect(payments).isEmpty());
    }

    @Test
    void convertsToMonthlyCost() {
        assertEquals(new BigDecimal("10.00"), BillingInterval.YEARLY.toMonthly(new BigDecimal("120.00")));
        assertEquals(new BigDecimal("43.33"), BillingInterval.WEEKLY.toMonthly(new BigDecimal("10.00")));
    }

    private Payment debit(final String date, final String amount, final String name, final String creditor,
            final String mandate) {
        return this.payment(date, amount, name, null, creditor, mandate);
    }

    private Payment payment(final String date, final String amount, final String name, final String purpose,
            final String creditor, final String mandate) {
        return new Payment(this.nextId++, LocalDate.parse(date), new BigDecimal(amount), name, null, purpose, creditor,
                mandate, null);
    }
}
