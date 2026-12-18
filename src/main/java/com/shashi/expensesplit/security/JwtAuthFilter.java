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
 * Ye filter har request par chalta hai (OncePerRequestFilter = ek request par ek baar).
 *
 * Kaam: "Authorization: Bearer <token>" header padho, token check karo,
 * aur agar sahi hai to Spring ko bata do ki "ye request is user ki hai".
 * Agar token nahi hai ya galat hai, to kuch mat karo - aage Spring Security
 * khud 401 (unauthorized) de dega.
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

        // Header aisa dikhta hai: "Bearer eyJhbGciOi..."
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7); // "Bearer " ke baad ka part

            if (jwtService.isValid(token)) {
                String email = jwtService.extractEmail(token);
                Optional<User> user = userRepository.findByEmail(email);

                // SecurityContext khali ho tabhi set karte hain (double set na ho)
                if (user.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(user.get(), null, new ArrayList<>());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // Is line ke baad poore request me "logged in user" available hai
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        // Aage badho (agli filter / controller tak)
        filterChain.doFilter(request, response);
    }
}
