package work.aloys.store.dto;

import lombok.Builder;
import lombok.Data;
import work.aloys.store.entity.Sale;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class SaleResponse {

    private Long id;
    private String customerName;
    private BigDecimal total;
    private LocalDateTime soldAt;
    private List<SaleItemResponse> items;

    public static SaleResponse from(Sale sale) {
        return SaleResponse.builder()
                .id(sale.getId())
                .customerName(sale.getCustomerName())
                .total(sale.getTotal())
                .soldAt(sale.getSoldAt())
                .items(sale.getItems().stream().map(SaleItemResponse::from).toList())
                .build();
    }
}
