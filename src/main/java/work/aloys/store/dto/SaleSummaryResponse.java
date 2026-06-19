package work.aloys.store.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SaleSummaryResponse {
    private BigDecimal todayRevenue;
    private long      todaySales;
    private BigDecimal weekRevenue;
    private long      weekSales;
    private BigDecimal totalRevenue;
    private long      totalSales;
}
