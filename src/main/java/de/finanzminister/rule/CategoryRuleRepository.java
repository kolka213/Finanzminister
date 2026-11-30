package de.finanzminister.rule;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CategoryRuleRepository implements PanacheRepository<CategoryRule> {

    public List<CategoryRule> listByPriority() {
        return this.listAll(Sort.by("priority").and("id"));
    }

    public Optional<CategoryRule> findSame(final RuleField field, final MatchType matchType, final String pattern) {
        return this.find("field = ?1 and matchType = ?2 and lower(pattern) = lower(?3)", field, matchType, pattern)
                .firstResultOptional();
    }
}
