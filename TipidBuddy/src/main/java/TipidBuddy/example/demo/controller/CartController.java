package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.dto.CartItemResponse;
import TipidBuddy.example.demo.dto.CartResponse;
import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.model.CartItem;
import TipidBuddy.example.demo.model.Product;
import TipidBuddy.example.demo.model.User;
import TipidBuddy.example.demo.repository.CartItemRepository;
import TipidBuddy.example.demo.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartController(CartItemRepository cartItemRepository, ProductRepository productRepository) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    public record AddCartItemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record UpdateCartQuantityRequest(
            @NotNull @Min(0) Integer quantity
    ) {}

    @GetMapping
    @Transactional(readOnly = true)
    public CartResponse getCart(@AuthenticationPrincipal User customer) {
        return buildCartResponse(customer.getId());
    }

    @PostMapping("/items")
    @Transactional
    public CartResponse addItem(
            @AuthenticationPrincipal User customer,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));

        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Product is inactive: " + product.getName());
        }

        CartItem item = cartItemRepository.findByCustomerIdAndProductId(customer.getId(), product.getId())
                .orElseGet(() -> {
                    CartItem newItem = new CartItem();
                    newItem.setCustomer(customer);
                    newItem.setProduct(product);
                    newItem.setQuantity(0);
                    return newItem;
                });

        int newQuantity = item.getQuantity() + request.quantity();
        if (product.getStockQuantity() < newQuantity) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock for: " + product.getName() + " (available: " + product.getStockQuantity() + ")");
        }

        item.setQuantity(newQuantity);
        item.setUpdatedAt(LocalDateTime.now());
        cartItemRepository.save(item);

        return buildCartResponse(customer.getId());
    }

    @PatchMapping("/items/{productId}")
    @Transactional
    public CartResponse updateQuantity(
            @AuthenticationPrincipal User customer,
            @PathVariable Long productId,
            @Valid @RequestBody UpdateCartQuantityRequest request
    ) {
        CartItem item = cartItemRepository.findByCustomerIdAndProductId(customer.getId(), productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Item not in cart"));

        if (request.quantity() == 0) {
            cartItemRepository.delete(item);
            return buildCartResponse(customer.getId());
        }

        Product product = item.getProduct();
        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Product is inactive: " + product.getName());
        }

        if (product.getStockQuantity() < request.quantity()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Insufficient stock for: " + product.getName() + " (available: " + product.getStockQuantity() + ")");
        }

        item.setQuantity(request.quantity());
        item.setUpdatedAt(LocalDateTime.now());
        cartItemRepository.save(item);

        return buildCartResponse(customer.getId());
    }

    @DeleteMapping("/items/{productId}")
    @Transactional
    public CartResponse removeItem(
            @AuthenticationPrincipal User customer,
            @PathVariable Long productId
    ) {
        cartItemRepository.deleteByCustomerIdAndProductId(customer.getId(), productId);
        return buildCartResponse(customer.getId());
    }

    @DeleteMapping
    @Transactional
    public CartResponse clearCart(@AuthenticationPrincipal User customer) {
        cartItemRepository.deleteAllByCustomerId(customer.getId());
        return buildCartResponse(customer.getId());
    }

    private CartResponse buildCartResponse(Long customerId) {
        List<CartItem> cartItems = cartItemRepository.findAllByCustomerIdOrderByIdAsc(customerId);
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;

        List<CartItemResponse> responses = cartItems.stream().map(ci -> {
            Product p = ci.getProduct();
            BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
            return new CartItemResponse(
                    p.getId(),
                    p.getName(),
                    p.getSeller() != null ? p.getSeller().getStoreName() : null,
                    p.getPrice(),
                    ci.getQuantity(),
                    p.getStockQuantity(),
                    lineTotal
            );
        }).toList();

        for (CartItemResponse r : responses) {
            subtotal = subtotal.add(r.lineTotal());
            totalItems += r.quantity();
        }

        return new CartResponse(responses, totalItems, subtotal);
    }
}