package de.schwabe.finanzminister.category;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import java.util.List;

@Path("/categories")
public class CategoryResource {

    private final CategoryRepository categoryRepository;

    public CategoryResource(final CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GET
    public List<CategoryDto> list() {
        return this.categoryRepository.listSorted().stream()
                .map(CategoryDto::from)
                .toList();
    }
}
