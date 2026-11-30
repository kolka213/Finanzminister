package de.finanzminister.rule;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class CategoryRuleRepository implements PanacheRepository<CategoryRule> {

    public List<CategoryRule> listByPriority() {
        return this.listAll(Sort.by("priority").and("id"));
    }
}
