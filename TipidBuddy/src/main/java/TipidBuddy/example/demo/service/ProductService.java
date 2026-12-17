
package TipidBuddy.example.demo.service;

import TipidBuddy.example.demo.dto.ProductResponse;
import TipidBuddy.example.demo.model.Product;
import TipidBuddy.example.demo.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String category, String q) {

        if (category != null && category.isBlank()) {
            category = null;
        }

        if (q != null && q.isBlank()) {
            q = null;
        }

        List<Product> products =
            productRepository.searchProducts(category, q);

        return products.stream()
            .map(product -> new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getSeller().getStoreName()
            ))
            .toList();
    }
}
