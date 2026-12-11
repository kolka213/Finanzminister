package de.schwabe.finanzminister.rule;

/**
 * A rule derived from a transaction but not saved yet.
 *
 * @param matchingTransactions number of the user's transactions the rule would match
 */
public record RuleProposal(RuleField field, MatchType matchType, String pattern, long matchingTransactions) {
}
