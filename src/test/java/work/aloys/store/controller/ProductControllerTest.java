package work.aloys.store.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import work.aloys.store.dto.ProductRequest;
import work.aloys.store.dto.ProductResponse;
import work.aloys.store.exception.ResourceNotFoundException;
import work.aloys.store.service.ProductService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@DisplayName("ProductController Integration Tests (MockMvc)")
class ProductControllerTest {

    @Autowired
    private WebApplicationContext context;

    // Instantiate directly — ObjectMapper is not a registered bean in Spring Boot 4 test context
    // JavaTimeModule handles LocalDateTime serialization in ProductResponse
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @MockitoBean
    private ProductService productService;

    private MockMvc mockMvc;
    private ProductResponse sampleResponse;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        sampleResponse = ProductResponse.builder()
                .id(1L).name("MacBook Pro").description("Apple laptop")
                .price(new BigDecimal("1999.99")).stock(10).lowStockThreshold(5)
                .stockStatus("IN_STOCK")
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .build();

        sampleRequest = new ProductRequest();
        sampleRequest.setName("MacBook Pro");
        sampleRequest.setDescription("Apple laptop");
        sampleRequest.setPrice(new BigDecimal("1999.99"));
        sampleRequest.setStock(10);
        sampleRequest.setLowStockThreshold(5);
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/products returns 200 with product list")
    void getAll_returns200() throws Exception {
        when(productService.findAll()).thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("MacBook Pro"))
                .andExpect(jsonPath("$[0].stockStatus").value("IN_STOCK"));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/products/{id} returns 200 when product exists")
    void getById_returns200() throws Exception {
        when(productService.findById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("MacBook Pro"));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/products/{id} returns 404 when not found")
    void getById_returns404() throws Exception {
        when(productService.findById(99L))
                .thenThrow(new ResourceNotFoundException("Product not found with id: 99"));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    @DisplayName("POST /api/products returns 201 with created product")
    void create_returns201() throws Exception {
        when(productService.create(any(ProductRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("MacBook Pro"));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /api/products returns 400 when name is blank")
    void create_validationFails() throws Exception {
        sampleRequest.setName(""); // fails @NotBlank

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /api/products/{id} returns 200 with updated product")
    void update_returns200() throws Exception {
        when(productService.update(eq(1L), any(ProductRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(put("/api/products/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("MacBook Pro"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /api/products/{id} returns 204 for ADMIN")
    void delete_returns204ForAdmin() throws Exception {
        doNothing().when(productService).delete(1L);

        mockMvc.perform(delete("/api/products/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("DELETE /api/products/{id} returns 403 for regular USER")
    void delete_returns403ForUser() throws Exception {
        mockMvc.perform(delete("/api/products/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/products/stock/out-of-stock returns out-of-stock products")
    void getOutOfStock_returns200() throws Exception {
        ProductResponse outOfStock = ProductResponse.builder()
                .id(2L).name("Old TV").price(BigDecimal.TEN).stock(0)
                .stockStatus("OUT_OF_STOCK").lowStockThreshold(5)
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();

        when(productService.findOutOfStock()).thenReturn(List.of(outOfStock));

        mockMvc.perform(get("/api/products/stock/out-of-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockStatus").value("OUT_OF_STOCK"));
    }

    @Test
    @DisplayName("GET /api/products returns 401 when not authenticated")
    void getAll_returns401_whenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }
}
