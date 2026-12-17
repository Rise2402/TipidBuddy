package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.service.OrderQueryService;

import TipidBuddy.example.demo.security.CurrentUser;
import TipidBuddy.example.demo.dto.OrderDtos.*;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Read-side order endpoints. POST /api/orders (checkout) lives in the Main Backend Dev's controller. */
@RestController
public class OrderViewController {
    private final OrderQueryService service;
    public OrderViewController(OrderQueryService service) { this.service = service; }

    @GetMapping("/api/orders")
    public List<CustomerOrderResponse> myOrders() {
        return service.customerHistory(CurrentUser.requireCustomer());
    }

    @GetMapping("/api/seller/orders")
    public List<SellerOrderItemResponse> incoming() {
        return service.sellerIncoming(CurrentUser.requireSeller());
    }

    @PatchMapping("/api/seller/orders/{orderItemId}/complete")
    public CompleteResponse complete(@PathVariable Long orderItemId) {
        return service.complete(CurrentUser.requireSeller(), orderItemId);
    }
}
