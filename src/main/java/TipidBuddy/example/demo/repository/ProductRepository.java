package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.Category;
import TipidBuddy.example.demo.model.Product;

import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
        SELECT p FROM Product p JOIN FETCH p.seller s
        WHERE p.isActive = true AND p.stockQuantity > 0
          AND (LOWER(p.name) LIKE :pattern OR LOWER(s.storeName) LIKE :pattern)
        ORDER BY p.id DESC""")
    List<Product> searchStorefront(@Param("pattern") String pattern);

    @Query("""
        SELECT p FROM Product p JOIN FETCH p.seller s
        WHERE p.isActive = true AND p.stockQuantity > 0 AND p.category = :category
          AND (LOWER(p.name) LIKE :pattern OR LOWER(s.storeName) LIKE :pattern)
        ORDER BY p.id DESC""")
    List<Product> searchStorefrontByCategory(@Param("category") Category category,
                                             @Param("pattern") String pattern);

    List<Product> findBySellerIdAndIsActiveTrueOrderByIdAsc(Long sellerId);

    /** Used by checkout (Main Backend Dev). Call inside @Transactional; 0 rows updated => throw & roll back. */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty " +
           "WHERE p.id = :id AND p.stockQuantity >= :qty AND p.isActive = true")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);
}
