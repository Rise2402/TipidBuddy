package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.seller s
            WHERE p.isActive = true
              AND p.stockQuantity > 0
              AND (:category IS NULL OR :category = '' OR p.category = :category)
              AND (:q IS NULL OR :q = '' OR
                   LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(s.storeName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    List<Product> searchStorefront(
            @Param("category") String category,
            @Param("q") String q
    );

    default List<Product> searchProducts(String category, String q) {
        return searchStorefront(category, q);
    }

    List<Product> findAllBySellerIdAndIsActiveTrueOrderByIdDesc(Long sellerId);

    @Modifying
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty " +
           "WHERE p.id = :id AND p.stockQuantity >= :qty AND p.isActive = true")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);
}