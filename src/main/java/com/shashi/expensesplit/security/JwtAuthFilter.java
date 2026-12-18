package com.shashi.expensesplit.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Optional;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.UserRepository;

/**
 * This filter runs on every request (OncePerRequestFilter = once per request).
 *
 * What it does: read the "Authorization: Bearer <token>" header, check the token,
 * and if it is valid tell Spring that "this request belongs to that user".
 * If the token is missing or invalid it does nothing, and Spring Security
 * answers with 401 (unauthorized) further down the chain.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        // The header looks like this: "Bearer eyJhbGciOi..."
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7); // everything after "Bearer "

            if (jwtService.isValid(token)) {
                String email = jwtService.extractEmail(token);
                Optional<User> user = userRepository.findByEmail(email);

                // Only set it when the SecurityContext is still empty (do not overwrite)
                if (user.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(user.get(), null, new ArrayList<>());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // After this line the logged in user is available for the whole request
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        // Carry on to the next filter / the controller
        filterChain.doFilter(request, response);
    }
}
