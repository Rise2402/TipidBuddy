package TipidBuddy.example.demo.security;

import TipidBuddy.example.demo.exception.ApiException;
import org.springframework.http.HttpStatus;

import TipidBuddy.example.demo.model.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * TokenAuthFilter stores the User entity as the Authentication principal;
 * this helper reads it back so controllers/services get the logged-in user.
 */
public final class CurrentUser {
    private CurrentUser() {}

    public static User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof User user)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        }
        return user;
    }

    public static User requireSeller() { return requireRole("SELLER"); }
    public static User requireCustomer() { return requireRole("CUSTOMER"); }

    private static User requireRole(String role) {
        User user = get();
        if (!role.equals(String.valueOf(user.getRole()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This action is for " + role + " accounts only");
        }
        return user;
    }
}
