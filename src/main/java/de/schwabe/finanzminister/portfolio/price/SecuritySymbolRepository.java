package de.schwabe.finanzminister.portfolio.price;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
public class SecuritySymbolRepository implements PanacheRepository<SecuritySymbol> {

    public Optional<SecuritySymbol> findByIsin(final PriceProviderType provider, final String isin) {
        return this.find("provider = ?1 and isin = ?2", provider, isin).firstResultOptional();
    }
}
