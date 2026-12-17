package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CustomerOrderResponse(
        Long orderId,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        List<CustomerOrderItemResponse> items
) {}
