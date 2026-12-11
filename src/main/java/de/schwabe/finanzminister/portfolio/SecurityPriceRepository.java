package de.schwabe.finanzminister.portfolio;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Tuple;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class SecurityPriceRepository implements PanacheRepository<SecurityPrice> {

    public List<SecurityPrice> listByUser(final long userId) {
        return this.list("user.id", Sort.by("isin").and("priceDate"), userId);
    }

    public Optional<SecurityPrice> findByDate(final long userId, final String isin, final LocalDate priceDate) {
        return this.find("user.id = ?1 and isin = ?2 and priceDate = ?3", userId, isin, priceDate)
                .firstResultOptional();
    }

    /**
     * When the user's market price of each security was last fetched.
     */
    public Map<String, OffsetDateTime> lastFetchedByIsin(final long userId) {
        return this.getEntityManager().createQuery("""
                        select p.isin, max(p.fetchedAt) from SecurityPrice p
                        where p.user.id = :userId and p.fetchedAt is not null
                        group by p.isin
                        """, Tuple.class)
                .setParameter("userId", userId)
                .getResultList().stream()
                .collect(Collectors.toMap(row -> row.get(0, String.class),
                        row -> row.get(1, OffsetDateTime.class)));
    }
}
