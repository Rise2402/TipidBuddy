package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.seller"})
    List<Order> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
