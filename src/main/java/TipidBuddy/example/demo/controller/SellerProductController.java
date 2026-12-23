package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.security.CurrentUser;
import TipidBuddy.example.demo.dto.ProductDtos.*;
import TipidBuddy.example.demo.service.ProductService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    @PostMapping("/upload-image")
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        CurrentUser.requireSeller();
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select an image file"));
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType();
        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
        if (extension.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only JPG, PNG, and WebP images are allowed"));
        }

        try {
            Path uploadDirectory = Paths.get("uploads").toAbsolutePath().normalize();
            Files.createDirectories(uploadDirectory);

            String filename = UUID.randomUUID() + extension;
            Path target = uploadDirectory.resolve(filename).normalize();
            if (!target.startsWith(uploadDirectory)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid file path"));
            }

            file.transferTo(target);
            return ResponseEntity.ok(Map.of("imageUrl", "/uploads/" + filename));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to save image"));
        }
    }
}
