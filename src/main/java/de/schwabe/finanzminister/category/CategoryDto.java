package de.schwabe.finanzminister.category;

public record CategoryDto(Long id, String name, String code, CategoryKind kind, Long parentId, String color) {

    public static CategoryDto from(final Category category) {
        return new CategoryDto(category.getId(), category.getName(),
                category.getCode().orElse(null), category.getKind(),
                category.getParent().map(Category::getId).orElse(null), category.getColor());
    }
}
