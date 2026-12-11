package de.schwabe.finanzminister.refund;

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
import java.time.OffsetDateTime;

/**
 * Groups expenses paid in advance with the refunds that paid them back. The bookings point to the link; their
 * offset parts net out of income and expenses (see {@link RefundNetting}).
 */
@Entity
@Table(name = "refund_link")
public class RefundLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected RefundLink() {
    }

    public RefundLink(final User user) {
        this.user = user;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
