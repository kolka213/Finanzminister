package de.schwabe.finanzminister.savings;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Amount the user wants to save, optionally by a target date. Progress is the balance of the linked account or,
 * without an account, the manually tracked saved amount.
 */
@Entity
@Table(name = "savings_goal")
public class SavingsGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "target_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmount;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "saved_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal savedAmount = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected SavingsGoal() {
    }

    public SavingsGoal(final User user) {
        this.user = user;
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

    public BigDecimal getTargetAmount() {
        return this.targetAmount;
    }

    public Optional<LocalDate> getTargetDate() {
        return Optional.ofNullable(this.targetDate);
    }

    public Optional<Account> getAccount() {
        return Optional.ofNullable(this.account);
    }

    public BigDecimal getSavedAmount() {
        return this.savedAmount;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void update(final String name, final BigDecimal targetAmount, final Optional<LocalDate> targetDate,
            final Optional<Account> account, final BigDecimal savedAmount) {
        this.name = name;
        this.targetAmount = targetAmount;
        this.targetDate = targetDate.orElse(null);
        this.account = account.orElse(null);
        this.savedAmount = savedAmount;
    }
}
