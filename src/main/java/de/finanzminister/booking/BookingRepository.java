package de.finanzminister.booking;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class BookingRepository implements PanacheRepository<Booking> {

    public Optional<Booking> findByFingerprint(final long accountId, final String fingerprint) {
        return this.find("account.id = ?1 and fingerprint = ?2", accountId, fingerprint).firstResultOptional();
    }

    public Set<String> fingerprints(final long accountId) {
        return new HashSet<>(this.getEntityManager()
                .createQuery("select b.fingerprint from Booking b where b.account.id = :accountId", String.class)
                .setParameter("accountId", accountId)
                .getResultList());
    }

    /**
     * Löscht vorgemerkte Umsätze im Zeitraum. Sie werden beim nächsten Import gebucht oder erneut vorgemerkt geliefert.
     */
    public long deletePending(final long accountId, final LocalDate from, final LocalDate to) {
        return this.delete("account.id = ?1 and status = ?2 and bookingDate between ?3 and ?4",
                accountId, BookingStatus.PENDING, from, to);
    }
}
