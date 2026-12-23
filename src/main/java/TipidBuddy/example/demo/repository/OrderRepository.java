package TipidBuddy.example.demo.repository;

import TipidBuddy.example.demo.model.Order;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.seller"})
    List<Order> findByCustomer_IdOrderByCreatedAtDescIdDesc(Long customerId);
}
