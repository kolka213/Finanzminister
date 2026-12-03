package de.finanzminister.rule;

import de.finanzminister.category.Category;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
public class RuleService {

    /** Eigene Regeln gehen den Standardregeln vor. */
    static final int USER_RULE_PRIORITY = 10;

    private final CategoryRuleRepository ruleRepository;

    public RuleService(final CategoryRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    public List<RuleDto> listAll() {
        return this.ruleRepository.listByPriority().stream().map(RuleDto::from).toList();
    }

    /**
     * Legt eine eigene Regel an oder ändert die Kategorie einer gleichlautenden Regel.
     */
    @Transactional
    public CategoryRule upsert(final RuleSuggestion suggestion, final Category category) {
        final CategoryRule rule = this.ruleRepository
                .findSame(suggestion.field(), suggestion.matchType(), suggestion.pattern())
                .orElseGet(() -> new CategoryRule(category, suggestion.field(), suggestion.matchType(),
                        suggestion.pattern(), USER_RULE_PRIORITY));
        rule.setCategory(category);
        this.ruleRepository.persist(rule);
        return rule;
    }

    @Transactional
    public boolean delete(final long id) {
        return this.ruleRepository.deleteById(id);
    }
}
