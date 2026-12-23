package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.model.Order;
import TipidBuddy.example.demo.model.OrderItem;
import TipidBuddy.example.demo.model.Product;
import TipidBuddy.example.demo.model.User;
import TipidBuddy.example.demo.repository.OrderRepository;
import TipidBuddy.example.demo.repository.ProductRepository;
import TipidBuddy.example.demo.repository.UserRepository;
import TipidBuddy.example.demo.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public OrderController(ProductRepository productRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public record CartItemRequest(
            @NotNull Long productId,
            @NotNull @Min(value = 1, message = "Quantity must be at least 1") Integer quantity
    ) {}

    public record CreateOrderRequest(
            @NotEmpty(message = "Cart cannot be empty") List<@Valid CartItemRequest> items
    ) {}

    public record CreateOrderResponse(
            Long orderId,
            BigDecimal totalAmount,
            LocalDateTime createdAt
    ) {}

    private record LineDraft(Long productId, Long sellerId, int quantity, BigDecimal unitPrice) {}

    @PostMapping
    @Transactional
    public ResponseEntity<CreateOrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest req) {

        User currentUser = CurrentUser.requireCustomer();

        // Merge duplicate productIds in case frontend cart has repeated entries
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (CartItemRequest item : req.items()) {
            mergedQuantities.merge(item.productId(), item.quantity(), Integer::sum);
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<LineDraft> drafts = new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found: " + productId));

            // Capture fields before deductStock() clears the persistence context
            String productName = product.getName();
            BigDecimal unitPrice = product.getPrice();
            Long sellerId = product.getSeller().getId();

            int updatedRows = productRepository.deductStock(productId, qty);
            if (updatedRows == 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Insufficient stock for product: " + productName);
            }

            totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(qty)));
            drafts.add(new LineDraft(productId, sellerId, qty, unitPrice));
        }

        Order order = new Order(userRepository.getReferenceById(currentUser.getId()), totalAmount);
        for (LineDraft d : drafts) {
            Product prodRef = productRepository.getReferenceById(d.productId());
            User sellerRef = userRepository.getReferenceById(d.sellerId());
            order.addItem(new OrderItem(prodRef, sellerRef, d.quantity(), d.unitPrice()));
        }

        // Order has CascadeType.ALL on items, so saving order persists order_items too
        Order savedOrder = orderRepository.save(order);

        return ResponseEntity.ok(new CreateOrderResponse(
                savedOrder.getId(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt()
        ));
    }
}
