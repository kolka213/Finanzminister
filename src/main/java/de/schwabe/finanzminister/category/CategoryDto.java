package de.schwabe.finanzminister.category;

import org.jetbrains.annotations.Nullable;

public record CategoryDto(Long id, String name, @Nullable String code, CategoryKind kind, @Nullable Long parentId,
        String color) {

    public static CategoryDto from(final Category category) {
        return new CategoryDto(category.getId(), category.getName(),
                category.getCode().orElse(null), category.getKind(),
                category.getParent().map(Category::getId).orElse(null), category.getColor());
    }
}
