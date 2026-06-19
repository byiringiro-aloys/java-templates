package work.aloys.store.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import work.aloys.store.scheduler.InventoryScheduler;

import java.util.Map;

@RestController
@RequestMapping("/api/scheduler")
@RequiredArgsConstructor
public class SchedulerController {

    private final InventoryScheduler inventoryScheduler;

    @GetMapping("/cron")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> getCronExpression() {
        return ResponseEntity.ok(Map.of("cron", inventoryScheduler.getCronExpression()));
    }

    @PutMapping("/cron")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> updateCronExpression(@RequestBody Map<String, String> request) {
        String newCron = request.get("cron");
        if (newCron == null || newCron.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cron expression is required"));
        }
        
        try {
            inventoryScheduler.updateCronExpression(newCron);
            return ResponseEntity.ok(Map.of(
                    "message", "Cron expression updated successfully",
                    "cron", inventoryScheduler.getCronExpression()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid cron expression"));
        }
    }
}
