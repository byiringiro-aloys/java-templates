package work.aloys.store.dto;

import lombok.Builder;
import lombok.Data;
import work.aloys.store.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private Integer lowStockThreshold;
    private String stockStatus;   // "OUT_OF_STOCK" | "LOW_STOCK" | "IN_STOCK"
    private String categoryName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductResponse from(Product p) {
        String status;
        if (p.isOutOfStock()) {
            status = "OUT_OF_STOCK";
        } else if (p.isLowStock()) {
            status = "LOW_STOCK";
        } else {
            status = "IN_STOCK";
        }

        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .stock(p.getStock())
                .lowStockThreshold(p.getLowStockThreshold())
                .stockStatus(status)
                .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
