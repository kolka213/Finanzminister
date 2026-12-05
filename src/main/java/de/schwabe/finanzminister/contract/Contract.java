package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Recurring payment such as a subscription, an insurance or a loan.
 */
@Entity
@Table(name = "contract")
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "counterparty_name", length = 200)
    private String counterpartyName;

    @Column(name = "creditor_id", length = 40)
    private String creditorId;

    @Column(name = "mandate_reference", length = 80)
    private String mandateReference;

    @Column(name = "expected_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal expectedAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_interval", nullable = false, length = 20)
    private BillingInterval billingInterval;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "first_seen")
    private LocalDate firstSeen;

    @Column(name = "last_seen")
    private LocalDate lastSeen;

    @Column(name = "detection_key", length = 200)
    private String detectionKey;

    @Column(nullable = false)
    private boolean ignored;

    protected Contract() {
    }

    public Contract(final User user, final String name, final BigDecimal expectedAmount,
            final BillingInterval billingInterval) {
        this.user = user;
        this.name = name;
        this.expectedAmount = expectedAmount;
        this.billingInterval = billingInterval;
    }

    public Contract(final User user, final String detectionKey, final String name, final BigDecimal expectedAmount,
            final BillingInterval billingInterval) {
        this(user, name, expectedAmount, billingInterval);
        this.detectionKey = detectionKey;
    }

    public Long getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public String getName() {
        return this.name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public Optional<String> getDetectionKey() {
        return Optional.ofNullable(this.detectionKey);
    }

    public boolean isIgnored() {
        return this.ignored;
    }

    public void setIgnored(final boolean ignored) {
        this.ignored = ignored;
    }

    public void setExpectedAmount(final BigDecimal expectedAmount) {
        this.expectedAmount = expectedAmount;
    }

    public void setBillingInterval(final BillingInterval billingInterval) {
        this.billingInterval = billingInterval;
    }

    public Optional<String> getCounterpartyName() {
        return Optional.ofNullable(this.counterpartyName);
    }

    public void setCounterpartyName(final String counterpartyName) {
        this.counterpartyName = counterpartyName;
    }

    public Optional<String> getCreditorId() {
        return Optional.ofNullable(this.creditorId);
    }

    public void setCreditorId(final String creditorId) {
        this.creditorId = creditorId;
    }

    public Optional<String> getMandateReference() {
        return Optional.ofNullable(this.mandateReference);
    }

    public void setMandateReference(final String mandateReference) {
        this.mandateReference = mandateReference;
    }

    public BigDecimal getExpectedAmount() {
        return this.expectedAmount;
    }

    public BillingInterval getBillingInterval() {
        return this.billingInterval;
    }

    public Optional<Category> getCategory() {
        return Optional.ofNullable(this.category);
    }

    public void setCategory(final Category category) {
        this.category = category;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setActive(final boolean active) {
        this.active = active;
    }

    public Optional<LocalDate> getFirstSeen() {
        return Optional.ofNullable(this.firstSeen);
    }

    public Optional<LocalDate> getLastSeen() {
        return Optional.ofNullable(this.lastSeen);
    }

    public void markSeen(final LocalDate date) {
        this.firstSeen = this.getFirstSeen().filter(first -> first.isBefore(date)).orElse(date);
        this.lastSeen = this.getLastSeen().filter(last -> last.isAfter(date)).orElse(date);
    }

    public void setSeen(final LocalDate firstSeen, final LocalDate lastSeen) {
        this.firstSeen = firstSeen;
        this.lastSeen = lastSeen;
    }

    /**
     * Expected next debit, based on the last one.
     */
    public Optional<LocalDate> getNextDue() {
        return this.getLastSeen().map(this.billingInterval::next);
    }

    public BigDecimal getMonthlyCost() {
        return this.billingInterval.toMonthly(this.expectedAmount);
    }
}
