package work.aloys.store.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import work.aloys.store.entity.Product;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategoryId(Long categoryId);

    List<Product> findByNameContainingIgnoreCase(String name);

    /** Products with stock == 0 */
    List<Product> findByStock(int stock);

    /** Products with stock > 0 AND stock <= their individual threshold */
    @Query("SELECT p FROM Product p WHERE p.stock > 0 AND p.stock <= p.lowStockThreshold")
    List<Product> findLowStockProducts();

    /** Products with stock == 0 */
    @Query("SELECT p FROM Product p WHERE p.stock = 0")
    List<Product> findOutOfStockProducts();

    /** Combined: out-of-stock OR low-stock */
    @Query("SELECT p FROM Product p WHERE p.stock = 0 OR (p.stock > 0 AND p.stock <= p.lowStockThreshold)")
    List<Product> findAllCriticalStockProducts();
}
