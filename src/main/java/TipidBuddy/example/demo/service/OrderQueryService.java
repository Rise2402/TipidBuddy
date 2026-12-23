package TipidBuddy.example.demo.service;

import TipidBuddy.example.demo.model.Order;
import TipidBuddy.example.demo.model.OrderItem;
import TipidBuddy.example.demo.model.OrderStatus;
import TipidBuddy.example.demo.repository.OrderItemRepository;
import TipidBuddy.example.demo.repository.OrderRepository;
import org.springframework.http.HttpStatus;

import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.dto.OrderDtos.*;
import TipidBuddy.example.demo.model.User;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderQueryService {
    private final OrderRepository orders;
    private final OrderItemRepository items;

    public OrderQueryService(OrderRepository orders, OrderItemRepository items) {
        this.orders = orders; this.items = items;
    }

    @Transactional(readOnly = true)
    public List<CustomerOrderResponse> customerHistory(User customer) {
        return orders.findByCustomer_IdOrderByCreatedAtDescIdDesc(customer.getId())
                     .stream().map(CustomerOrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SellerOrderItemResponse> sellerIncoming(User seller) {
        return items.findBySeller_IdOrderByOrder_CreatedAtDescIdDesc(seller.getId())
                    .stream().map(SellerOrderItemResponse::from).toList();
    }

    @Transactional
    public CompleteResponse complete(User seller, Long orderItemId) {
        OrderItem item = items.findById(orderItemId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order item not found"));
        if (!item.getSeller().getId().equals(seller.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only complete your own order items");
        }
        item.setStatus(OrderStatus.COMPLETED); // idempotent if already COMPLETED
        return new CompleteResponse(item.getId(), item.getStatus());
    }
}
