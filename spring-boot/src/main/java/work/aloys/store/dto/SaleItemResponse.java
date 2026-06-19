package work.aloys.store.dto;

import lombok.Builder;
import lombok.Data;
import work.aloys.store.entity.SaleItem;

import java.math.BigDecimal;

@Data
@Builder
public class SaleItemResponse {

    private Long productId;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public static SaleItemResponse from(SaleItem item) {
        return SaleItemResponse.builder()
                .productId(item.getProduct().getId())
                .productName(item.getProductName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
