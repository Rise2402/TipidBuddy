package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.OrderItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @EntityGraph(attributePaths = {"order", "product"})
    List<OrderItem> findAllBySellerIdOrderByOrder_CreatedAtDesc(Long sellerId);
}
