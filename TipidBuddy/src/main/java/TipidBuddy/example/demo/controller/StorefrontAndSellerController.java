package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.dto.*;
import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.model.Order;
import TipidBuddy.example.demo.model.OrderItem;
import TipidBuddy.example.demo.model.OrderItemStatus;
import TipidBuddy.example.demo.model.Product;
import TipidBuddy.example.demo.model.User;
import TipidBuddy.example.demo.repository.OrderItemRepository;
import TipidBuddy.example.demo.repository.OrderRepository;
import TipidBuddy.example.demo.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
public class StorefrontAndSellerController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public StorefrontAndSellerController(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository
    ) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public record CreateOrderItemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record CreateOrderRequest(
            @NotEmpty @Valid List<CreateOrderItemRequest> items
    ) {}

    @GetMapping("/seller/products")
    public List<SellerProductResponse> listSellerProducts(@AuthenticationPrincipal User seller) {
        return productRepository.findAllBySellerIdAndIsActiveTrueOrderByIdDesc(seller.getId()).stream()
                .map(this::toSellerProductResponse)
                .toList();
    }

    @PostMapping("/seller/products")
    public SellerProductResponse addProduct(
            @AuthenticationPrincipal User seller,
            @Valid @RequestBody ProductUpsertRequest request
    ) {
        Product product = new Product();
        product.setSeller(seller);
        product.setName(request.name().trim());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        product.setIsActive(true);

        return toSellerProductResponse(productRepository.save(product));
    }

    @PutMapping("/seller/products/{id}")
    public SellerProductResponse updateProduct(
            @AuthenticationPrincipal User seller,
            @PathVariable Long id,
            @Valid @RequestBody ProductUpsertRequest request
    ) {
        Product product = getOwnedProduct(id, seller.getId());
        product.setName(request.name().trim());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());

        return toSellerProductResponse(productRepository.save(product));
    }

    @DeleteMapping("/seller/products/{id}")
    @Transactional
    public DeleteMessageResponse deleteProduct(
            @AuthenticationPrincipal User seller,
            @PathVariable Long id
    ) {
        Product product = getOwnedProduct(id, seller.getId());
        product.setIsActive(false);
        productRepository.save(product);
        return new DeleteMessageResponse("Product deleted");
    }

    @PostMapping("/orders")
    @Transactional
    public ResponseEntity<CustomerOrderResponse> createOrder(
            @AuthenticationPrincipal User customer,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        Order order = new Order();
        order.setCustomer(customer);
        order.setCreatedAt(LocalDateTime.now());

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> savedItems = new ArrayList<>();

        for (CreateOrderItemRequest itemReq : request.items()) {
            Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found: " + itemReq.productId()));

            if (Boolean.FALSE.equals(product.getIsActive())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Product is inactive: " + product.getName());
            }

            if (product.getStockQuantity() < itemReq.quantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Insufficient stock for: " + product.getName());
            }

            product.setStockQuantity(product.getStockQuantity() - itemReq.quantity());
            productRepository.save(product);

            BigDecimal unitPrice = product.getPrice();
            totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity())));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setSeller(product.getSeller());
            orderItem.setQuantity(itemReq.quantity());
            orderItem.setUnitPrice(unitPrice);
            orderItem.setStatus(OrderItemStatus.PENDING);

            savedItems.add(orderItem);
        }

        order.setTotalAmount(totalAmount);
        order.setItems(savedItems);

        Order savedOrder = orderRepository.save(order);
        orderItemRepository.saveAll(savedItems);

        CustomerOrderResponse response = new CustomerOrderResponse(
                savedOrder.getId(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt(),
                savedItems.stream()
                        .map(item -> new CustomerOrderItemResponse(
                                item.getProduct().getName(),
                                item.getSeller().getStoreName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getStatus().name()
                        ))
                        .toList()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/orders")
    public List<CustomerOrderResponse> getCustomerOrders(@AuthenticationPrincipal User customer) {
        return orderRepository.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                .map(order -> new CustomerOrderResponse(
                        order.getId(),
                        order.getTotalAmount(),
                        order.getCreatedAt(),
                        order.getItems().stream()
                                .map(item -> new CustomerOrderItemResponse(
                                        item.getProduct().getName(),
                                        item.getSeller().getStoreName(),
                                        item.getQuantity(),
                                        item.getUnitPrice(),
                                        item.getStatus().name()
                                ))
                                .toList()
                ))
                .toList();
    }

    @GetMapping("/seller/orders")
    public List<SellerOrderItemResponse> getSellerOrders(@AuthenticationPrincipal User seller) {
        return orderItemRepository.findAllBySellerIdOrderByOrder_CreatedAtDesc(seller.getId()).stream()
                .map(item -> new SellerOrderItemResponse(
                        item.getId(),
                        item.getOrder().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getStatus().name(),
                        item.getOrder().getCreatedAt()
                ))
                .toList();
    }

    @PatchMapping("/seller/orders/{orderItemId}/complete")
    @Transactional
    public OrderItemStatusResponse completeOrderItem(
            @AuthenticationPrincipal User seller,
            @PathVariable Long orderItemId
    ) {
        OrderItem item = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order item not found"));

        if (!item.getSeller().getId().equals(seller.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not own this order item");
        }

        item.setStatus(OrderItemStatus.COMPLETED);
        OrderItem saved = orderItemRepository.save(item);
        return new OrderItemStatusResponse(saved.getId(), saved.getStatus().name());
    }

    private Product getOwnedProduct(Long productId, Long sellerId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!product.getSeller().getId().equals(sellerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not own this product");
        }
        return product;
    }

    private SellerProductResponse toSellerProductResponse(Product p) {
        return new SellerProductResponse(
                p.getId(),
                p.getName(),
                p.getCategory(),
                p.getPrice(),
                p.getStockQuantity()
        );
    }
}