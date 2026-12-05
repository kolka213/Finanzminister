package de.schwabe.finanzminister.rule;

import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ForbiddenActionException;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.user.CurrentUser;
import de.schwabe.finanzminister.user.User;
import de.schwabe.finanzminister.user.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
public class RuleService {

    /** User rules take precedence over the default rules. */
    static final int USER_RULE_PRIORITY = 10;

    private final CategoryRuleRepository ruleRepository;
    private final CategorizationService categorizationService;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public RuleService(final CategoryRuleRepository ruleRepository,
            final CategorizationService categorizationService, final UserRepository userRepository,
            final CurrentUser currentUser) {
        this.ruleRepository = ruleRepository;
        this.categorizationService = categorizationService;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    public List<RuleDto> listAll() {
        return this.ruleRepository.listForUser(this.currentUser.id()).stream().map(RuleDto::from).toList();
    }

    /**
     * Creates a user rule or changes the category of an identical existing rule.
     */
    @Transactional
    public CategoryRule upsert(final RuleSuggestion suggestion, final Category category) {
        final CategoryRule rule = this.ruleRepository
                .findSame(this.currentUser.id(), suggestion.field(), suggestion.matchType(), suggestion.pattern())
                .orElseGet(() -> new CategoryRule(this.currentUser.reference(), category, suggestion.field(), suggestion.matchType(),
                        suggestion.pattern(), USER_RULE_PRIORITY));
        rule.setCategory(category);
        this.ruleRepository.persist(rule);
        return rule;
    }

    /**
     * Deletes one of the user's rules and recategorizes their bookings. Default rules apply to all users,
     * so only an admin can delete them, and then the bookings of all users are recategorized.
     */
    @Transactional
    public void delete(final long id) {
        final CategoryRule rule = this.ruleRepository.findVisible(id, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RULE_NOT_FOUND));
        final boolean defaultRule = rule.getUser().isEmpty();
        if (defaultRule && !this.currentUser.isAdmin()) {
            throw new ForbiddenActionException(ErrorCode.RULE_DEFAULT_READ_ONLY);
        }
        this.ruleRepository.delete(rule);
        this.ruleRepository.flush();
        final List<Long> affectedUsers = defaultRule
                ? this.userRepository.listAll().stream().map(User::getId).toList()
                : List.of(this.currentUser.id());
        affectedUsers.forEach(this.categorizationService::recategorizeAll);
    }
}
