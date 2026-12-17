package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.security.CurrentUser;
import TipidBuddy.example.demo.dto.ProductDtos.*;
import TipidBuddy.example.demo.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seller/products")
public class SellerProductController {
    private final ProductService service;
    public SellerProductController(ProductService service) { this.service = service; }

    @GetMapping
    public List<SellerProductResponse> list() {
        return service.listForSeller(CurrentUser.requireSeller());
    }

    @PostMapping
    public SellerProductResponse create(@Valid @RequestBody ProductRequest req) {
        return service.create(CurrentUser.requireSeller(), req);
    }

    @PutMapping("/{id}")
    public SellerProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return service.update(CurrentUser.requireSeller(), id, req);
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable Long id) {
        return service.softDelete(CurrentUser.requireSeller(), id);
    }
}
