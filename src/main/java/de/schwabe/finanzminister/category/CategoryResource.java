package de.schwabe.finanzminister.category;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/categories")
@Tag(name = "Categories")
public class CategoryResource {

    private final CategoryRepository categoryRepository;

    public CategoryResource(final CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GET
    public List<CategoryDto> listCategories() {
        return this.categoryRepository.listSorted().stream()
                .map(CategoryDto::from)
                .toList();
    }
}
