package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;

public record CustomerOrderItemResponse(
        String productName,
        String storeName,
        Integer quantity,
        BigDecimal unitPrice,
        String status
) {}
