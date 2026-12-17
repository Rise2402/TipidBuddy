package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;

public record SellerProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        Integer stockQuantity
) {}
