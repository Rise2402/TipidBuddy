package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.OrderItem;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @EntityGraph(attributePaths = {"order", "product"})
    List<OrderItem> findBySeller_IdOrderByOrder_CreatedAtDescIdDesc(Long sellerId);
}
