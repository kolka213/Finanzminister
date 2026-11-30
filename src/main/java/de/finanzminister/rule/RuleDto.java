package de.finanzminister.rule;

public record RuleDto(Long id, Long categoryId, String categoryName, RuleField field, MatchType matchType,
        String pattern, int priority) {

    public static RuleDto from(final CategoryRule rule) {
        return new RuleDto(rule.getId(), rule.getCategory().getId(), rule.getCategory().getName(), rule.getField(),
                rule.getMatchType(), rule.getPattern(), rule.getPriority());
    }
}
