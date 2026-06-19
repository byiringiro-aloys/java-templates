package work.aloys.store.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import work.aloys.store.entity.Category;
import work.aloys.store.repository.CategoryRepository;

import java.util.List;

/**
 * Seeds the database with predefined categories on every startup.
 * Uses upsert-style logic — existing categories are never duplicated.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    /** Master list of predefined store categories */
    private static final List<CategoryEntry> CATEGORIES = List.of(
            new CategoryEntry("Smartphones",       "Mobile phones and accessories"),
            new CategoryEntry("Laptops",            "Notebooks, ultrabooks and workstations"),
            new CategoryEntry("Tablets",            "iPad, Android tablets and e-readers"),
            new CategoryEntry("Monitors",           "Desktop displays and screens"),
            new CategoryEntry("Keyboards & Mice",   "Input devices, gaming peripherals"),
            new CategoryEntry("Audio",              "Headphones, speakers and microphones"),
            new CategoryEntry("Cameras",            "DSLRs, mirrorless and action cameras"),
            new CategoryEntry("Storage",            "SSDs, HDDs, USB drives and memory cards"),
            new CategoryEntry("Networking",         "Routers, switches and network adapters"),
            new CategoryEntry("Printers & Scanners","Inkjet, laser printers and flatbed scanners"),
            new CategoryEntry("Gaming",             "Consoles, controllers and gaming gear"),
            new CategoryEntry("Smart Home",         "Smart speakers, bulbs and IoT devices"),
            new CategoryEntry("Wearables",          "Smartwatches, fitness bands and AR glasses"),
            new CategoryEntry("Power & Cables",     "Chargers, power banks and cables"),
            new CategoryEntry("Office Supplies",    "Stationery, paper and desk accessories")
    );

    @Override
    public void run(String... args) {
        int created = 0;
        for (CategoryEntry entry : CATEGORIES) {
            if (!categoryRepository.existsByName(entry.name())) {
                categoryRepository.save(
                        Category.builder()
                                .name(entry.name())
                                .description(entry.description())
                                .build()
                );
                created++;
            }
        }
        if (created > 0) {
            log.info("DataSeeder: inserted {} new categor{}.", created, created == 1 ? "y" : "ies");
        } else {
            log.info("DataSeeder: all categories already present — nothing to seed.");
        }
    }

    private record CategoryEntry(String name, String description) {}
}
