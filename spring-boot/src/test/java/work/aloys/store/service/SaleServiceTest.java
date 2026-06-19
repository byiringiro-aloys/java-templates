package work.aloys.store.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import work.aloys.store.dto.SaleItemRequest;
import work.aloys.store.dto.SaleRequest;
import work.aloys.store.dto.SaleResponse;
import work.aloys.store.entity.Product;
import work.aloys.store.entity.Sale;
import work.aloys.store.exception.ResourceNotFoundException;
import work.aloys.store.repository.ProductRepository;
import work.aloys.store.repository.SaleRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SaleService Unit Tests")
class SaleServiceTest {

    @Mock private SaleRepository    saleRepository;
    @Mock private ProductRepository productRepository;

    @InjectMocks private SaleService saleService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L).name("MacBook Pro")
                .price(new BigDecimal("1999.99"))
                .stock(10).lowStockThreshold(5)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .build();
    }

    private SaleRequest buildRequest(int qty) {
        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(1L);
        item.setQuantity(qty);

        SaleRequest req = new SaleRequest();
        req.setCustomerName("Alice");
        req.setItems(List.of(item));
        return req;
    }

    @Test
    @DisplayName("recordSale deducts stock and returns SaleResponse")
    void recordSale_success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Sale savedSale = Sale.builder()
                .id(1L).customerName("Alice")
                .total(new BigDecimal("3999.98"))
                .soldAt(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();
        when(saleRepository.save(any(Sale.class))).thenReturn(savedSale);

        SaleResponse response = saleService.recordSale(buildRequest(2));

        assertThat(response).isNotNull();
        assertThat(sampleProduct.getStock()).isEqualTo(8); // 10 - 2
        verify(productRepository).save(sampleProduct);
    }

    @Test
    @DisplayName("recordSale throws ResourceNotFoundException for unknown product")
    void recordSale_productNotFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.recordSale(buildRequest(1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("recordSale throws IllegalArgumentException when stock is insufficient")
    void recordSale_insufficientStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        // Request more than available (stock = 10)
        assertThatThrownBy(() -> saleService.recordSale(buildRequest(999)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    @DisplayName("findAll returns all sales newest first")
    void findAll_returnsSales() {
        Sale s = Sale.builder().id(1L).total(BigDecimal.TEN)
                .soldAt(LocalDateTime.now()).items(new ArrayList<>()).build();
        when(saleRepository.findAllByOrderBySoldAtDesc()).thenReturn(List.of(s));

        List<SaleResponse> result = saleService.findAll();
        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("findById throws ResourceNotFoundException for unknown id")
    void findById_notFound() {
        when(saleRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> saleService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
