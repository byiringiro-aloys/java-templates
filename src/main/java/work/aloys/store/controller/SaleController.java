package work.aloys.store.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import work.aloys.store.dto.SaleRequest;
import work.aloys.store.dto.SaleResponse;
import work.aloys.store.dto.SaleSummaryResponse;
import work.aloys.store.service.SaleService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    /** Record a new sale — decrements stock automatically */
    @PostMapping
    public ResponseEntity<SaleResponse> recordSale(@Valid @RequestBody SaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.recordSale(request));
    }

    /** All sales, newest first */
    @GetMapping
    public ResponseEntity<List<SaleResponse>> getAll() {
        return ResponseEntity.ok(saleService.findAll());
    }

    /** Single sale by ID */
    @GetMapping("/{id}")
    public ResponseEntity<SaleResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(saleService.findById(id));
    }

    /** Today / week / all-time revenue + count */
    @GetMapping("/summary")
    public ResponseEntity<SaleSummaryResponse> getSummary() {
        return ResponseEntity.ok(saleService.getSummary());
    }

    /** Sales within a date range  ?from=...&to=... (ISO datetime) */
    @GetMapping("/range")
    public ResponseEntity<List<SaleResponse>> getByRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(saleService.findByDateRange(from, to));
    }
}
