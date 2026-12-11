package de.schwabe.finanzminister.booking;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.contract.Contract;
import de.schwabe.finanzminister.refund.RefundLink;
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
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * A single booking (transaction) on an account.
 */
@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "value_date")
    private LocalDate valueDate;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(name = "booking_text", length = 80)
    private String bookingText;

    @Column(columnDefinition = "TEXT")
    private String purpose;

    @Column(name = "counterparty_name", length = 200)
    private String counterpartyName;

    @Column(name = "counterparty_iban", length = 34)
    private String counterpartyIban;

    @Column(name = "counterparty_bic", length = 11)
    private String counterpartyBic;

    @Column(name = "creditor_id", length = 40)
    private String creditorId;

    @Column(name = "mandate_reference", length = 80)
    private String mandateReference;

    @Column(name = "end_to_end_reference", length = 80)
    private String endToEndReference;

    @Column(name = "mcc_code", length = 4)
    private String mccCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "category_manual", nullable = false)
    private boolean categoryManual;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id")
    private Contract contract;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(name = "imported_at", nullable = false)
    private OffsetDateTime importedAt;

    @Column(name = "security_isin", length = 12)
    private String securityIsin;

    @Column(name = "security_name", length = 200)
    private String securityName;

    @Column(name = "security_quantity", precision = 19, scale = 6)
    private BigDecimal securityQuantity;

    @Column(name = "security_unit_price", precision = 19, scale = 6)
    private BigDecimal securityUnitPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_link_id")
    private RefundLink refundLink;

    @Column(name = "netted_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal nettedAmount = BigDecimal.ZERO;

    protected Booking() {
    }

    public Booking(final Account account, final LocalDate bookingDate, final BigDecimal amount,
            final BookingStatus status, final String fingerprint) {
        this.account = account;
        this.bookingDate = bookingDate;
        this.amount = amount;
        this.status = status;
        this.fingerprint = fingerprint;
        this.importedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public Account getAccount() {
        return this.account;
    }

    public LocalDate getBookingDate() {
        return this.bookingDate;
    }

    public Optional<LocalDate> getValueDate() {
        return Optional.ofNullable(this.valueDate);
    }

    public void setValueDate(final LocalDate valueDate) {
        this.valueDate = valueDate;
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    public String getCurrency() {
        return this.currency;
    }

    public void setCurrency(final String currency) {
        this.currency = currency;
    }

    public Optional<String> getBookingText() {
        return Optional.ofNullable(this.bookingText);
    }

    public void setBookingText(final String bookingText) {
        this.bookingText = bookingText;
    }

    public Optional<String> getPurpose() {
        return Optional.ofNullable(this.purpose);
    }

    public void setPurpose(final String purpose) {
        this.purpose = purpose;
    }

    public Optional<String> getCounterpartyName() {
        return Optional.ofNullable(this.counterpartyName);
    }

    public void setCounterpartyName(final String counterpartyName) {
        this.counterpartyName = counterpartyName;
    }

    public Optional<String> getCounterpartyIban() {
        return Optional.ofNullable(this.counterpartyIban);
    }

    public void setCounterpartyIban(final String counterpartyIban) {
        this.counterpartyIban = counterpartyIban;
    }

    public Optional<String> getCounterpartyBic() {
        return Optional.ofNullable(this.counterpartyBic);
    }

    public void setCounterpartyBic(final String counterpartyBic) {
        this.counterpartyBic = counterpartyBic;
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

    public Optional<String> getEndToEndReference() {
        return Optional.ofNullable(this.endToEndReference);
    }

    public void setEndToEndReference(final String endToEndReference) {
        this.endToEndReference = endToEndReference;
    }

    public Optional<String> getMccCode() {
        return Optional.ofNullable(this.mccCode);
    }

    public void setMccCode(final String mccCode) {
        this.mccCode = mccCode;
    }

    public BookingStatus getStatus() {
        return this.status;
    }

    public void setStatus(final BookingStatus status) {
        this.status = status;
    }

    public Optional<Category> getCategory() {
        return Optional.ofNullable(this.category);
    }

    public boolean isCategoryManual() {
        return this.categoryManual;
    }

    /**
     * Sets the category automatically, but only if it was not chosen manually.
     */
    public void assignCategoryAutomatically(final Category category) {
        if (!this.categoryManual) {
            this.category = category;
        }
    }

    public void assignCategoryManually(final Category category) {
        this.category = category;
        this.categoryManual = true;
    }

    public Optional<Contract> getContract() {
        return Optional.ofNullable(this.contract);
    }

    public void setContract(final Contract contract) {
        this.contract = contract;
    }

    public String getFingerprint() {
        return this.fingerprint;
    }

    public OffsetDateTime getImportedAt() {
        return this.importedAt;
    }

    /**
     * ISIN of the security bought or sold; empty for bookings that are not securities trades.
     */
    public Optional<String> getSecurityIsin() {
        return Optional.ofNullable(this.securityIsin);
    }

    public Optional<String> getSecurityName() {
        return Optional.ofNullable(this.securityName);
    }

    /**
     * Traded quantity, positive for a buy and negative for a sell.
     */
    public Optional<BigDecimal> getSecurityQuantity() {
        return Optional.ofNullable(this.securityQuantity);
    }

    public Optional<BigDecimal> getSecurityUnitPrice() {
        return Optional.ofNullable(this.securityUnitPrice);
    }

    public void setSecurityTrade(final String isin, final String name, final BigDecimal quantity,
            final BigDecimal unitPrice) {
        this.securityIsin = isin;
        this.securityName = name;
        this.securityQuantity = quantity;
        this.securityUnitPrice = unitPrice;
    }

    /**
     * The refund link that groups this booking with the expenses or refunds it offsets.
     */
    public Optional<RefundLink> getRefundLink() {
        return Optional.ofNullable(this.refundLink);
    }

    /**
     * Part of the amount offset by the other side of the refund link, with the sign of the amount; 0 without link.
     */
    public BigDecimal getNettedAmount() {
        return this.nettedAmount;
    }

    /**
     * Amount that counts as income or expense: the amount minus the part a refund link offsets.
     */
    public BigDecimal getCountedAmount() {
        return this.amount.subtract(this.nettedAmount);
    }

    public void linkRefund(final RefundLink link, final BigDecimal netted) {
        this.refundLink = link;
        this.nettedAmount = netted;
    }

    public void unlinkRefund() {
        this.refundLink = null;
        this.nettedAmount = BigDecimal.ZERO;
    }
}
