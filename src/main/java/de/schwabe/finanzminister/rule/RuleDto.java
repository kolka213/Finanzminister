package de.schwabe.finanzminister.rule;

public record RuleDto(Long id, Long categoryId, String categoryName, String categoryCode,
        RuleField field, MatchType matchType,
        String pattern, int priority, boolean shared) {

    public static RuleDto from(final CategoryRule rule) {
        return new RuleDto(rule.getId(), rule.getCategory().getId(), rule.getCategory().getName(),
                rule.getCategory().getCode().orElse(null), rule.getField(),
                rule.getMatchType(), rule.getPattern(), rule.getPriority(),
                rule.getUser().isEmpty());
    }
}
