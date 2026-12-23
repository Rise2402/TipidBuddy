package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.model.User;
import TipidBuddy.example.demo.repository.UserRepository;
import TipidBuddy.example.demo.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seller/store")
public class SellerStoreController {
    private final UserRepository userRepository;

    public SellerStoreController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public record StoreDetailsRequest(
            @NotBlank(message = "storeName is required")
            @Size(max = 100, message = "storeName must be 100 characters or fewer")
            String storeName,
            @Size(max = 500, message = "description must be 500 characters or fewer")
            String description,
            @Size(max = 255, message = "address must be 255 characters or fewer")
            String address,
            @Size(max = 30, message = "contactNumber must be 30 characters or fewer")
            String contactNumber
    ) {}

    public record StoreDetailsResponse(
            String storeName,
            String description,
            String address,
            String contactNumber
    ) {
        static StoreDetailsResponse from(User user) {
            return new StoreDetailsResponse(
                    user.getStoreName(),
                    user.getStoreDescription(),
                    user.getStoreAddress(),
                    user.getStoreContactNumber()
            );
        }
    }

    @GetMapping
    public StoreDetailsResponse getStoreDetails() {
        return StoreDetailsResponse.from(CurrentUser.requireSeller());
    }

    @PutMapping
    public StoreDetailsResponse updateStoreDetails(@Valid @RequestBody StoreDetailsRequest request) {
        User seller = CurrentUser.requireSeller();
        seller.setStoreName(request.storeName().trim());
        seller.setStoreDescription(normalizeOptional(request.description()));
        seller.setStoreAddress(normalizeOptional(request.address()));
        seller.setStoreContactNumber(normalizeOptional(request.contactNumber()));
        return StoreDetailsResponse.from(userRepository.save(seller));
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
