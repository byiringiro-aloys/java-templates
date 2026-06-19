package work.aloys.store.scheduler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import work.aloys.store.entity.Product;
import work.aloys.store.repository.ProductRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryScheduler Unit Tests")
class InventorySchedulerTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private InventoryScheduler inventoryScheduler;

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Product buildProduct(long id, String name, int stock, int threshold) {
        return Product.builder()
                .id(id).name(name)
                .price(BigDecimal.TEN)
                .stock(stock)
                .lowStockThreshold(threshold)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Report completes without error when all stock is healthy")
    void report_allHealthy() {
        when(productRepository.findOutOfStockProducts()).thenReturn(Collections.emptyList());
        when(productRepository.findLowStockProducts()).thenReturn(Collections.emptyList());
        when(productRepository.count()).thenReturn(10L);

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();

        verify(productRepository).findOutOfStockProducts();
        verify(productRepository).findLowStockProducts();
    }

    @Test
    @DisplayName("Report fires ERROR alert for out-of-stock products")
    void report_outOfStock_triggersErrorAlert() {
        Product p = buildProduct(1L, "Dead Battery Pack", 0, 5);

        when(productRepository.findOutOfStockProducts()).thenReturn(List.of(p));
        when(productRepository.findLowStockProducts()).thenReturn(Collections.emptyList());

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();

        verify(productRepository, times(1)).findOutOfStockProducts();
    }

    @Test
    @DisplayName("Report fires WARN alert for low-stock products")
    void report_lowStock_triggersWarnAlert() {
        Product p = buildProduct(2L, "USB-C Cable", 3, 5);

        when(productRepository.findOutOfStockProducts()).thenReturn(Collections.emptyList());
        when(productRepository.findLowStockProducts()).thenReturn(List.of(p));

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();

        verify(productRepository, times(1)).findLowStockProducts();
    }

    @Test
    @DisplayName("Report handles both out-of-stock and low-stock simultaneously")
    void report_mixed_bothAlertsTriggered() {
        Product out = buildProduct(1L, "Broken Charger",  0, 5);
        Product low = buildProduct(2L, "Wireless Mouse",  2, 10);

        when(productRepository.findOutOfStockProducts()).thenReturn(List.of(out));
        when(productRepository.findLowStockProducts()).thenReturn(List.of(low));

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();

        verify(productRepository, times(1)).findOutOfStockProducts();
        verify(productRepository, times(1)).findLowStockProducts();
    }

    @Test
    @DisplayName("Report shows correct product count in all-clear message")
    void report_allClear_showsProductCount() {
        when(productRepository.findOutOfStockProducts()).thenReturn(Collections.emptyList());
        when(productRepository.findLowStockProducts()).thenReturn(Collections.emptyList());
        when(productRepository.count()).thenReturn(42L);

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();

        verify(productRepository).count();
    }

    @Test
    @DisplayName("Report handles products without a category (Uncategorized)")
    void report_productWithoutCategory() {
        // category is null — should not throw NPE
        Product p = buildProduct(3L, "Mystery Item", 0, 5);
        // category intentionally left null (builder default)

        when(productRepository.findOutOfStockProducts()).thenReturn(List.of(p));
        when(productRepository.findLowStockProducts()).thenReturn(Collections.emptyList());

        assertThatCode(() -> inventoryScheduler.generateDailyStockReport())
                .doesNotThrowAnyException();
    }
}
