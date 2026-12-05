package de.schwabe.finanzminister.contract;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ContractRepository implements PanacheRepository<Contract> {

    public Optional<Contract> findByDetectionKey(final long userId, final String detectionKey) {
        return this.find("user.id = ?1 and detectionKey = ?2", userId, detectionKey).firstResultOptional();
    }

    public Optional<Contract> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }

    public List<Contract> listSorted(final long userId) {
        return this.list("user.id", Sort.by("active", Sort.Direction.Descending).and("name"), userId);
    }
}
