package TipidBuddy.example.demo.dto;

import TipidBuddy.example.demo.model.Category;
import TipidBuddy.example.demo.model.Product;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ProductDtos {
    private ProductDtos() {}

    public record ProductRequest(
        @NotBlank(message = "name is required") String name,
        @NotNull(message = "category is required") Category category,
        @NotNull(message = "price is required")
        @DecimalMin(value = "0.00", inclusive = false, message = "price must be greater than 0") BigDecimal price,
        @NotNull(message = "stockQuantity is required")
        @Min(value = 0, message = "stockQuantity must be 0 or more") Integer stockQuantity
    ) {}

    /** GET /api/products (public storefront) */
    public record StorefrontProductResponse(Long id, String name, Category category,
                                            BigDecimal price, int stockQuantity, String storeName) {
        public static StorefrontProductResponse from(Product p) {
            return new StorefrontProductResponse(p.getId(), p.getName(), p.getCategory(),
                p.getPrice(), p.getStockQuantity(), p.getSeller().getStoreName());
        }
    }

    /** Seller inventory endpoints (list / add / update) */
    public record SellerProductResponse(Long id, String name, Category category,
                                        BigDecimal price, int stockQuantity) {
        public static SellerProductResponse from(Product p) {
            return new SellerProductResponse(p.getId(), p.getName(), p.getCategory(),
                p.getPrice(), p.getStockQuantity());
        }
    }

    public record MessageResponse(String message) {}
}
