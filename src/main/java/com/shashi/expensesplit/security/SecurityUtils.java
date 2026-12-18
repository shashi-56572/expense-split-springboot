package com.shashi.expensesplit.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.service.ApiException;

/**
 * Tiny helper: "who is logged in right now?"
 * Better in one place than writing SecurityContextHolder everywhere in the controllers.
 */
public final class SecurityUtils {

    private SecurityUtils() {
        // utility class, it is never instantiated
    }

    public static User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof User)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please log in first");
        }
        return (User) authentication.getPrincipal();
    }
}
