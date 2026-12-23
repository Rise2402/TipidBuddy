package TipidBuddy.example.demo.service;

import TipidBuddy.example.demo.model.Category;
import TipidBuddy.example.demo.model.Product;
import TipidBuddy.example.demo.repository.ProductRepository;
import org.springframework.http.HttpStatus;

import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.dto.ProductDtos.*;
import TipidBuddy.example.demo.model.User;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository repo;
    public ProductService(ProductRepository repo) { this.repo = repo; }

    @Transactional(readOnly = true)
    public List<StorefrontProductResponse> storefront(String category, String q) {
        String pattern = "%" + (q == null ? "" : q.trim().toLowerCase()) + "%";
        List<Product> products;
        if (category == null || category.isBlank()) {
            products = repo.searchStorefront(pattern);
        } else {
            products = repo.searchStorefrontByCategory(parseCategory(category), pattern);
        }
        return products.stream().map(StorefrontProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SellerProductResponse> listForSeller(User seller) {
        return repo.findBySellerIdAndIsActiveTrueOrderByIdAsc(seller.getId())
                   .stream().map(SellerProductResponse::from).toList();
    }

    @Transactional
    public SellerProductResponse create(User seller, ProductRequest req) {
        Product p = new Product(seller, req.name().trim(), req.category(), req.price(), req.stockQuantity());
        p.setImageUrl(req.imageUrl());
        return SellerProductResponse.from(repo.save(p));
    }

    @Transactional
    public SellerProductResponse update(User seller, Long id, ProductRequest req) {
        Product p = findOwned(seller, id);
        p.setName(req.name().trim());
        p.setCategory(req.category());
        p.setPrice(req.price());
        p.setStockQuantity(req.stockQuantity());
        if (req.imageUrl() != null) {
            p.setImageUrl(req.imageUrl());
        }
        return SellerProductResponse.from(p);
    }

    /** Soft delete only: never removes the row. */
    @Transactional
    public MessageResponse softDelete(User seller, Long id) {
        findOwned(seller, id).setActive(false);
        return new MessageResponse("Product deleted");
    }

    private Product findOwned(User seller, Long id) {
        Product p = repo.findById(id)
            .filter(Product::isActive)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!p.getSeller().getId().equals(seller.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only modify your own products");
        }
        return p;
    }

    private Category parseCategory(String raw) {
        try { return Category.valueOf(raw.trim().toUpperCase()); }
        catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid category. Use SARI_SARI, WET_MARKET, or FOOD");
        }
    }
}
