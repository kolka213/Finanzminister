package de.schwabe.finanzminister.rule;

import org.jetbrains.annotations.Nullable;

public record RuleDto(Long id, Long categoryId, String categoryName, @Nullable String categoryCode,
        RuleField field, MatchType matchType,
        String pattern, int priority, boolean shared) {

    public static RuleDto from(final CategoryRule rule) {
        return new RuleDto(rule.getId(), rule.getCategory().getId(), rule.getCategory().getName(),
                rule.getCategory().getCode().orElse(null), rule.getField(),
                rule.getMatchType(), rule.getPattern(), rule.getPriority(),
                rule.getUser().isEmpty());
    }
}
