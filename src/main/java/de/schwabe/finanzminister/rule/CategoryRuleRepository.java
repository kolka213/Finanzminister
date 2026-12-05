package de.schwabe.finanzminister.rule;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CategoryRuleRepository implements PanacheRepository<CategoryRule> {

    /**
     * The user's own rules and the shared default rules, by priority.
     */
    public List<CategoryRule> listForUser(final long userId) {
        return this.list("user is null or user.id = ?1", Sort.by("priority").and("id"), userId);
    }

    public Optional<CategoryRule> findVisible(final long id, final long userId) {
        return this.find("id = ?1 and (user is null or user.id = ?2)", id, userId).firstResultOptional();
    }

    /**
     * Finds an identical rule among the user's own rules.
     */
    public Optional<CategoryRule> findSame(final long userId, final RuleField field, final MatchType matchType,
            final String pattern) {
        return this.find("user.id = ?1 and field = ?2 and matchType = ?3 and lower(pattern) = lower(?4)",
                userId, field, matchType, pattern).firstResultOptional();
    }
}
