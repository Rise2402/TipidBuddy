package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;

public record StorefrontProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        Integer stockQuantity,
        String storeName
) {}
