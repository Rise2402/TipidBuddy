package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        Long productId,
        String productName,
        String storeName,
        BigDecimal unitPrice,
        Integer quantity,
        Integer availableStock,
        BigDecimal lineTotal
) {}