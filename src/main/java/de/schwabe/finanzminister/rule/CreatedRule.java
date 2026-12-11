package de.schwabe.finanzminister.rule;

import org.jetbrains.annotations.Nullable;

/**
 * Result of creating a rule from a transaction.
 *
 * @param previousCategoryName category of an identical rule that existed before and was changed, if any
 * @param recategorized        number of transactions whose category changed because of the rule
 */
public record CreatedRule(RuleDto rule, @Nullable String previousCategoryName, int recategorized) {
}
