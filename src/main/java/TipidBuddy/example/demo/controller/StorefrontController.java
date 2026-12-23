package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.dto.ProductDtos;
import TipidBuddy.example.demo.service.ProductService;

import TipidBuddy.example.demo.dto.ProductDtos.StorefrontProductResponse;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class StorefrontController {
    private final ProductService service;
    public StorefrontController(ProductService service) { this.service = service; }

    @GetMapping
    public List<StorefrontProductResponse> browse(@RequestParam(required = false) String category,
                                                  @RequestParam(required = false) String q) {
        return service.storefront(category, q);
    }
}
