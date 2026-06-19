package work.aloys.store.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;
import work.aloys.store.entity.Product;
import work.aloys.store.repository.ProductRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Daily end-of-day inventory stock report.
 *
 * Severity levels:
 *   OUT OF STOCK  →  ERROR  (🚨 immediate restocking required)
 *   LOW STOCK     →  WARN   (⚠️  restocking recommended soon)
 *   All clear     →  INFO   (✅  everything fine)
 *
 * Schedule is configurable via:
 *   app.scheduler.stock-report-cron=0 59 23 * * *   (default: 23:59 every day)
 */
@Component
@Slf4j
public class InventoryScheduler implements SchedulingConfigurer {

    private final ProductRepository productRepository;
    private String cronExpression;

    public InventoryScheduler(ProductRepository productRepository, 
                              @Value("${app.scheduler.stock-report-cron:0 0 17 * * *}") String cronExpression) {
        this.productRepository = productRepository;
        this.cronExpression = cronExpression;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addTriggerTask(
                this::generateDailyStockReport,
                triggerContext -> {
                    CronTrigger cronTrigger = new CronTrigger(cronExpression);
                    return cronTrigger.nextExecution(triggerContext);
                }
        );
    }

    public void updateCronExpression(String newCronExpression) {
        this.cronExpression = newCronExpression;
        log.info("InventoryScheduler cron expression updated to: {}", newCronExpression);
    }

    public String getCronExpression() {
        return cronExpression;
    }

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String LINE  = "═".repeat(64);
    private static final String DASH  = "─".repeat(64);

    public void generateDailyStockReport() {

        String timestamp       = LocalDateTime.now().format(FORMATTER);
        List<Product> outOfStock = productRepository.findOutOfStockProducts();
        List<Product> lowStock   = productRepository.findLowStockProducts();

        boolean hasOutOfStock = !outOfStock.isEmpty();
        boolean hasLowStock   = !lowStock.isEmpty();

        // ── Header ──────────────────────────────────────────────────────────
        log.info(LINE);
        log.info("  📦  DAILY INVENTORY REPORT  —  {}", timestamp);
        log.info(LINE);

        // ── OUT OF STOCK — ERROR level (owner must act NOW) ─────────────────
        if (hasOutOfStock) {
            log.error(LINE);
            log.error("  🚨🚨🚨  CRITICAL STOCK ALERT  🚨🚨🚨");
            log.error("  {} PRODUCT(S) ARE COMPLETELY OUT OF STOCK!", outOfStock.size());
            log.error("  *** IMMEDIATE RESTOCKING REQUIRED ***");
            log.error(LINE);
            for (Product p : outOfStock) {
                log.error("  🚨  OUT OF STOCK"
                                + " | ID: {}"
                                + " | Product: '{}'"
                                + " | Category: {}"
                                + " | Stock: 0  ← RESTOCK NOW",
                        p.getId(),
                        p.getName(),
                        categoryName(p));
            }
            log.error(DASH);
        } else {
            log.info("  ✅  OUT OF STOCK  :  No products are out of stock.");
        }

        // ── LOW STOCK — WARN level (owner should plan restocking) ───────────
        if (hasLowStock) {
            log.warn(DASH);
            log.warn("  ⚠️  WARNING: {} PRODUCT(S) ARE RUNNING LOW ON STOCK", lowStock.size());
            log.warn("  Action recommended: schedule restocking soon.");
            log.warn(DASH);
            for (Product p : lowStock) {
                log.warn("  ⚠️  LOW STOCK"
                                + " | ID: {}"
                                + " | Product: '{}'"
                                + " | Category: {}"
                                + " | Stock: {} / {} (threshold)",
                        p.getId(),
                        p.getName(),
                        categoryName(p),
                        p.getStock(),
                        p.getLowStockThreshold());
            }
            log.warn(DASH);
        } else {
            log.info("  ✅  LOW STOCK    :  No products are running low.");
        }

        // ── Summary ──────────────────────────────────────────────────────────
        if (hasOutOfStock || hasLowStock) {
            summarizeWithAlert(outOfStock.size(), lowStock.size(), timestamp);
        } else {
            log.info(DASH);
            log.info("  ✅  SUMMARY: All {} products are sufficiently stocked.",
                    productRepository.count());
            log.info(LINE);
        }
    }

    /**
     * Fires an ERROR-level summary banner so the owner cannot miss it in any
     * log aggregation tool (Kibana, CloudWatch, Splunk, etc.).
     */
    private void summarizeWithAlert(int outCount, int lowCount, String timestamp) {
        log.error(LINE);
        log.error("  🚨  STOCK ALERT SUMMARY  —  {}", timestamp);
        log.error(LINE);

        if (outCount > 0) {
            log.error("  ❌  OUT OF STOCK : {} product(s)  →  RESTOCK IMMEDIATELY", outCount);
        }
        if (lowCount > 0) {
            log.error("  ⚠️  LOW STOCK    : {} product(s)  →  Plan restocking soon", lowCount);
        }

        log.error(DASH);
        log.error("  📧  Please review the full report above and take action.");
        log.error("  💡  Tip: raise lowStockThreshold on products to get earlier warnings.");
        log.error(LINE);
    }

    private String categoryName(Product p) {
        return p.getCategory() != null ? p.getCategory().getName() : "Uncategorized";
    }
}
