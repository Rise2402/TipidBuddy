package TipidBuddy.example.demo.dto;

import TipidBuddy.example.demo.model.Order;
import TipidBuddy.example.demo.model.OrderItem;
import TipidBuddy.example.demo.model.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record CustomerOrderItemResponse(String productName, String storeName, int quantity,
                                            BigDecimal unitPrice, OrderStatus status) {
        public static CustomerOrderItemResponse from(OrderItem i) {
            return new CustomerOrderItemResponse(i.getProduct().getName(), i.getSeller().getStoreName(),
                i.getQuantity(), i.getUnitPrice(), i.getStatus());
        }
    }

    public record CustomerOrderResponse(Long orderId, BigDecimal totalAmount, LocalDateTime createdAt,
                                        List<CustomerOrderItemResponse> items) {
        public static CustomerOrderResponse from(Order o) {
            return new CustomerOrderResponse(o.getId(), o.getTotalAmount(), o.getCreatedAt(),
                o.getItems().stream().map(CustomerOrderItemResponse::from).toList());
        }
    }

    public record SellerOrderItemResponse(Long orderItemId, Long orderId, String productName, int quantity,
                                          BigDecimal unitPrice, OrderStatus status, LocalDateTime createdAt) {
        public static SellerOrderItemResponse from(OrderItem i) {
            return new SellerOrderItemResponse(i.getId(), i.getOrder().getId(), i.getProduct().getName(),
                i.getQuantity(), i.getUnitPrice(), i.getStatus(), i.getOrder().getCreatedAt());
        }
    }

    public record CompleteResponse(Long orderItemId, OrderStatus status) {}
}
