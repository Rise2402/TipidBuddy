package TipidBuddy.example.demo.controller;

import TipidBuddy.example.demo.exception.ApiException;
import TipidBuddy.example.demo.model.User;
import TipidBuddy.example.demo.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "Password must be at least 6 characters") String password,
            @NotBlank String role,
            String storeName
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record AuthResponse(
            Long userId,
            String email,
            String role,
            String storeName,
            String token
    ) {}

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedRole = req.role().trim().toUpperCase();

        if (!normalizedRole.equals("CUSTOMER") && !normalizedRole.equals("SELLER")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Role must be CUSTOMER or SELLER");
        }

        if (normalizedRole.equals("SELLER") && (req.storeName() == null || req.storeName().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Store name is required for SELLER accounts");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(normalizedRole);
        user.setStoreName(normalizedRole.equals("SELLER") ? req.storeName().trim() : null);
        user.setAuthToken(UUID.randomUUID().toString());

        User saved = userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStoreName(),
                saved.getAuthToken()
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        user.setAuthToken(UUID.randomUUID().toString());
        User saved = userRepository.save(user);

        return ResponseEntity.ok(new AuthResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getRole(),
                saved.getStoreName(),
                saved.getAuthToken()
        ));
    }
}
