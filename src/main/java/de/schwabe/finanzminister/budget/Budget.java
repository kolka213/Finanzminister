package de.schwabe.finanzminister.budget;

import de.schwabe.finanzminister.category.Category;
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
import java.time.OffsetDateTime;

/**
 * Monthly spending limit for a category.
 */
@Entity
@Table(name = "budget")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "monthly_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyLimit;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Budget() {
    }

    public Budget(final User user, final Category category, final BigDecimal monthlyLimit) {
        this.user = user;
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public Category getCategory() {
        return this.category;
    }

    public BigDecimal getMonthlyLimit() {
        return this.monthlyLimit;
    }

    public void setMonthlyLimit(final BigDecimal monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
