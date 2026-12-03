package de.finanzminister.contract;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ContractRepository implements PanacheRepository<Contract> {

    public Optional<Contract> findByDetectionKey(final String detectionKey) {
        return this.find("detectionKey", detectionKey).firstResultOptional();
    }

    public List<Contract> listSorted() {
        return this.listAll(Sort.by("active", Sort.Direction.Descending).and("name"));
    }
}
