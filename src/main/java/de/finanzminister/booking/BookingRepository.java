package de.finanzminister.booking;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class BookingRepository implements PanacheRepository<Booking> {

    public Optional<Booking> findByFingerprint(final long accountId, final String fingerprint) {
        return this.find("account.id = ?1 and fingerprint = ?2", accountId, fingerprint).firstResultOptional();
    }
}
