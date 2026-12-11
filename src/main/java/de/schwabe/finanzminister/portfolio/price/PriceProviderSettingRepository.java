package de.schwabe.finanzminister.portfolio.price;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PriceProviderSettingRepository implements PanacheRepository<PriceProviderSetting> {

    public Optional<PriceProviderSetting> findByUser(final long userId) {
        return this.find("user.id", userId).firstResultOptional();
    }

    public List<Long> listUserIds() {
        return this.getEntityManager()
                .createQuery("select s.user.id from PriceProviderSetting s order by s.user.id", Long.class)
                .getResultList();
    }
}
