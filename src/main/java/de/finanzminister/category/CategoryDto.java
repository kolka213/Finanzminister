package de.finanzminister.category;

public record CategoryDto(Long id, String name, CategoryKind kind, Long parentId, String color) {

    public static CategoryDto from(final Category category) {
        return new CategoryDto(category.getId(), category.getName(), category.getKind(),
                category.getParent().map(Category::getId).orElse(null), category.getColor());
    }
}
