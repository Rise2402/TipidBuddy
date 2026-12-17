
package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.dto.ProductResponse;
import TipidBuddy.example.demo.service.ProductService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductResponse> getProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q) {

        return productService.searchProducts(category, q);
    }
}
