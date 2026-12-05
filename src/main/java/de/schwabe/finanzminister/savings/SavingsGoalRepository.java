package de.schwabe.finanzminister.savings;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class SavingsGoalRepository implements PanacheRepository<SavingsGoal> {

    public List<SavingsGoal> listByUser(final long userId) {
        return this.find("select g from SavingsGoal g left join fetch g.account where g.user.id = ?1 "
                + "order by g.targetDate nulls last, g.id", userId).list();
    }

    public Optional<SavingsGoal> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }
}
