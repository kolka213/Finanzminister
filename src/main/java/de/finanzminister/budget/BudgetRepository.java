package de.finanzminister.budget;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class BudgetRepository implements PanacheRepository<Budget> {

    public Optional<Budget> findByCategory(final long categoryId) {
        return this.find("category.id", categoryId).firstResultOptional();
    }

    public List<Budget> listWithCategory() {
        return this.find("select b from Budget b join fetch b.category c order by c.name").list();
    }
}
