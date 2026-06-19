package work.aloys.store.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import work.aloys.store.dto.*;
import work.aloys.store.entity.Product;
import work.aloys.store.entity.Sale;
import work.aloys.store.entity.SaleItem;
import work.aloys.store.exception.ResourceNotFoundException;
import work.aloys.store.repository.ProductRepository;
import work.aloys.store.repository.SaleRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SaleService {

    private final SaleRepository    saleRepository;
    private final ProductRepository productRepository;

    // ── Record a new sale ─────────────────────────────────────────────────────

    public SaleResponse recordSale(SaleRequest request) {
        List<SaleItem> items    = new ArrayList<>();
        BigDecimal     total    = BigDecimal.ZERO;

        for (SaleItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with id: " + itemReq.getProductId()));

            if (product.getStock() < itemReq.getQuantity()) {
                throw new IllegalArgumentException(
                        "Insufficient stock for '" + product.getName() +
                        "'. Available: " + product.getStock() +
                        ", requested: " + itemReq.getQuantity());
            }

            // Deduct stock
            product.setStock(product.getStock() - itemReq.getQuantity());
            productRepository.save(product);

            BigDecimal subtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            total = total.add(subtotal);

            items.add(SaleItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(product.getPrice())
                    .subtotal(subtotal)
                    .build());
        }

        Sale sale = Sale.builder()
                .customerName(request.getCustomerName())
                .total(total)
                .items(items)
                .build();

        // Link items back to the sale
        sale.getItems().forEach(item -> item.setSale(sale));

        return SaleResponse.from(saleRepository.save(sale));
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<SaleResponse> findAll() {
        return saleRepository.findAllByOrderBySoldAtDesc()
                .stream()
                .map(SaleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SaleResponse findById(Long id) {
        return SaleResponse.from(
                saleRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Sale not found: " + id))
        );
    }

    @Transactional(readOnly = true)
    public List<SaleResponse> findByDateRange(LocalDateTime from, LocalDateTime to) {
        return saleRepository.findBySoldAtBetweenOrderBySoldAtDesc(from, to)
                .stream()
                .map(SaleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SaleSummaryResponse getSummary() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime weekStart  = LocalDate.now().minusDays(6).atStartOfDay();
        LocalDateTime tomorrow   = todayStart.plusDays(1);

        return SaleSummaryResponse.builder()
                .todayRevenue(saleRepository.sumTotalBetween(todayStart, tomorrow))
                .todaySales(saleRepository.countBetween(todayStart, tomorrow))
                .weekRevenue(saleRepository.sumTotalBetween(weekStart, tomorrow))
                .weekSales(saleRepository.countBetween(weekStart, tomorrow))
                .totalRevenue(saleRepository.sumTotalBetween(
                        LocalDateTime.of(2000, 1, 1, 0, 0), tomorrow.plusYears(100)))
                .totalSales(saleRepository.count())
                .build();
    }
}
