package de.schwabe.finanzminister.budget;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class BudgetRepository implements PanacheRepository<Budget> {

    public Optional<Budget> findByCategory(final long userId, final long categoryId) {
        return this.find("user.id = ?1 and category.id = ?2", userId, categoryId).firstResultOptional();
    }

    public Optional<Budget> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }

    public List<Budget> listWithCategory(final long userId) {
        return this.find("select b from Budget b join fetch b.category c where b.user.id = ?1 order by c.name",
                userId).list();
    }
}
