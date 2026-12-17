package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Query("""
            SELECT ci FROM CartItem ci
            JOIN FETCH ci.product p
            LEFT JOIN FETCH p.seller s
            WHERE ci.customer.id = :customerId
            ORDER BY ci.id ASC
            """)
    List<CartItem> findAllByCustomerIdOrderByIdAsc(@Param("customerId") Long customerId);

    Optional<CartItem> findByCustomerIdAndProductId(Long customerId, Long productId);
    void deleteByCustomerIdAndProductId(Long customerId, Long productId);
    void deleteAllByCustomerId(Long customerId);
}