package work.aloys.store.dto;

import lombok.Builder;
import lombok.Data;
import work.aloys.store.entity.Category;

@Data
@Builder
public class CategoryResponse {

    private Long id;
    private String name;
    private String description;
    private int productCount;

    public static CategoryResponse from(Category c) {
        return CategoryResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .productCount(c.getProducts() != null ? c.getProducts().size() : 0)
                .build();
    }
}
