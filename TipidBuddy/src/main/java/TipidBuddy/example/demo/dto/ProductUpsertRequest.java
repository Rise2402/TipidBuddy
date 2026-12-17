package TipidBuddy.example.demo.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductUpsertRequest(
        @NotBlank(message = "Product name is required") String name,
        @NotBlank(message = "Category is required")
        @Pattern(regexp = "SARI_SARI|WET_MARKET|FOOD", message = "Category must be SARI_SARI, WET_MARKET, or FOOD")
        String category,
        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        BigDecimal price,
        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity cannot be negative")
        Integer stockQuantity
) {}
