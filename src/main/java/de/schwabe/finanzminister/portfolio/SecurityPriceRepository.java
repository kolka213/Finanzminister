package de.schwabe.finanzminister.portfolio;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class SecurityPriceRepository implements PanacheRepository<SecurityPrice> {

    public List<SecurityPrice> listByUser(final long userId) {
        return this.list("user.id", Sort.by("isin").and("priceDate"), userId);
    }

    public Optional<SecurityPrice> findByDate(final long userId, final String isin, final LocalDate priceDate) {
        return this.find("user.id = ?1 and isin = ?2 and priceDate = ?3", userId, isin, priceDate)
                .firstResultOptional();
    }
}
