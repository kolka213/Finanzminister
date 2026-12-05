package de.schwabe.finanzminister.category;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CategoryRepository implements PanacheRepository<Category> {

    public List<Category> listSorted() {
        return this.listAll(Sort.by("kind").and("name"));
    }

    public Optional<Category> findByName(final String name) {
        return this.find("name", name).firstResultOptional();
    }
}
