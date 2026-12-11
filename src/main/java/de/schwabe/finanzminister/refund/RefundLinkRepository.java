package de.schwabe.finanzminister.refund;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class RefundLinkRepository implements PanacheRepository<RefundLink> {

    public Optional<RefundLink> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }

    /**
     * Deletes the user's links that no longer have any booking, e.g. after their account was deleted.
     */
    public long deleteEmpty(final long userId) {
        return this.getEntityManager()
                .createQuery("delete from RefundLink l where l.user.id = :userId "
                        + "and not exists (select b.id from Booking b where b.refundLink = l)")
                .setParameter("userId", userId)
                .executeUpdate();
    }
}
