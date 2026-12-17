package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SellerOrderItemResponse(
        Long orderItemId,
        Long orderId,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        String status,
        LocalDateTime createdAt
) {}
