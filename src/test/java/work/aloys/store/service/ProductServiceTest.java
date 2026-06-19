package work.aloys.store.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import work.aloys.store.dto.ProductRequest;
import work.aloys.store.dto.ProductResponse;
import work.aloys.store.entity.Product;
import work.aloys.store.exception.ResourceNotFoundException;
import work.aloys.store.repository.CategoryRepository;
import work.aloys.store.repository.ProductRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("MacBook Pro")
                .description("Apple laptop")
                .price(new BigDecimal("1999.99"))
                .stock(10)
                .lowStockThreshold(5)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ── findAll ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("findAll returns list of products")
    void findAll_returnsAllProducts() {
        when(productRepository.findAll()).thenReturn(List.of(sampleProduct));

        List<ProductResponse> result = productService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("MacBook Pro");
        verify(productRepository).findAll();
    }

    @Test
    @DisplayName("findAll returns empty list when no products exist")
    void findAll_returnsEmptyList() {
        when(productRepository.findAll()).thenReturn(List.of());

        List<ProductResponse> result = productService.findAll();

        assertThat(result).isEmpty();
    }

    // ── findById ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("findById returns product when found")
    void findById_returnsProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse result = productService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("MacBook Pro");
    }

    @Test
    @DisplayName("findById throws ResourceNotFoundException when not found")
    void findById_throwsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ── create ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("create saves and returns new product")
    void create_savesProduct() {
        ProductRequest request = new ProductRequest();
        request.setName("iPhone 15");
        request.setDescription("Apple phone");
        request.setPrice(new BigDecimal("999.00"));
        request.setStock(20);
        request.setLowStockThreshold(5);

        Product saved = Product.builder()
                .id(2L).name("iPhone 15").description("Apple phone")
                .price(new BigDecimal("999.00")).stock(20).lowStockThreshold(5)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .build();

        when(productRepository.save(any(Product.class))).thenReturn(saved);

        ProductResponse result = productService.create(request);

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getName()).isEqualTo("iPhone 15");
        verify(productRepository).save(any(Product.class));
    }

    // ── update ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("update modifies existing product")
    void update_modifiesProduct() {
        ProductRequest request = new ProductRequest();
        request.setName("MacBook Pro Updated");
        request.setDescription("Updated desc");
        request.setPrice(new BigDecimal("2099.99"));
        request.setStock(8);
        request.setLowStockThreshold(3);

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse result = productService.update(1L, request);

        assertThat(result.getName()).isEqualTo("MacBook Pro Updated");
        assertThat(result.getStock()).isEqualTo(8);
    }

    @Test
    @DisplayName("update throws ResourceNotFoundException when product not found")
    void update_throwsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        ProductRequest request = new ProductRequest();
        request.setName("X"); request.setPrice(BigDecimal.ONE); request.setStock(1);

        assertThatThrownBy(() -> productService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── delete ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("delete removes product successfully")
    void delete_removesProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        doNothing().when(productRepository).delete(sampleProduct);

        assertThatCode(() -> productService.delete(1L)).doesNotThrowAnyException();
        verify(productRepository).delete(sampleProduct);
    }

    // ── stock queries ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("findOutOfStock returns products with zero stock")
    void findOutOfStock_returnsCorrectProducts() {
        Product outOfStock = Product.builder()
                .id(3L).name("Old TV").price(BigDecimal.TEN).stock(0).lowStockThreshold(5)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();

        when(productRepository.findOutOfStockProducts()).thenReturn(List.of(outOfStock));

        List<ProductResponse> result = productService.findOutOfStock();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStockStatus()).isEqualTo("OUT_OF_STOCK");
    }

    @Test
    @DisplayName("findLowStock returns products with stock <= threshold")
    void findLowStock_returnsCorrectProducts() {
        Product lowStock = Product.builder()
                .id(4L).name("Headphones").price(BigDecimal.TEN).stock(3).lowStockThreshold(5)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();

        when(productRepository.findLowStockProducts()).thenReturn(List.of(lowStock));

        List<ProductResponse> result = productService.findLowStock();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStockStatus()).isEqualTo("LOW_STOCK");
    }
}
