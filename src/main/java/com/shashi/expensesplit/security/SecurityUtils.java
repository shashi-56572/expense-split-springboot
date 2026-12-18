package com.shashi.expensesplit.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.service.ApiException;

/**
 * Chhota helper: "abhi kaun logged in hai?"
 * Controller me baar-baar SecurityContextHolder likhne se better hai ek jagah rakhna.
 */
public final class SecurityUtils {

    private SecurityUtils() {
        // utility class, iska object nahi banta
    }

    public static User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof User)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Pehle login karo");
        }
        return (User) authentication.getPrincipal();
    }
}
