package de.schwabe.finanzminister.account;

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
import de.schwabe.finanzminister.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 34)
    private String iban;

    @Enumerated(EnumType.STRING)
    @Column(name = "bank_format", nullable = false, length = 40)
    private BankFormat bankFormat;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(precision = 15, scale = 2)
    private BigDecimal balance;

    @Column(name = "balance_date")
    private LocalDate balanceDate;

    @Column(name = "excluded_from_net_worth", nullable = false)
    private boolean excludedFromNetWorth;

    protected Account() {
    }

    public Account(final User user, final String name, final String iban, final BankFormat bankFormat) {
        this.user = user;
        this.name = name;
        this.iban = iban;
        this.bankFormat = bankFormat;
        this.createdAt = OffsetDateTime.now();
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

    public Optional<String> getIban() {
        return Optional.ofNullable(this.iban);
    }

    public BankFormat getBankFormat() {
        return this.bankFormat;
    }

    public String getCurrency() {
        return this.currency;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }

    public Optional<BigDecimal> getBalance() {
        return Optional.ofNullable(this.balance);
    }

    public Optional<LocalDate> getBalanceDate() {
        return Optional.ofNullable(this.balanceDate);
    }

    /**
     * Sets the balance as of the reference date. The balance history is calculated from it using the bookings.
     */
    public void setBalance(final BigDecimal balance, final LocalDate balanceDate) {
        this.balance = balance;
        this.balanceDate = balanceDate;
    }

    /**
     * Excluded accounts (for example loans) do not count towards net worth, the balance history and the forecast.
     */
    public boolean isExcludedFromNetWorth() {
        return this.excludedFromNetWorth;
    }

    public void setExcludedFromNetWorth(final boolean excludedFromNetWorth) {
        this.excludedFromNetWorth = excludedFromNetWorth;
    }
}
