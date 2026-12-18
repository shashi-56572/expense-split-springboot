package com.shashi.expensesplit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.shashi.expensesplit.security.JwtAuthFilter;

/**
 * Security settings for the whole app.
 *
 * Four important decisions here:
 * 1. /api/auth/** is open (getting a token cannot itself need a token)
 * 2. Every other /api/** needs a valid JWT
 * 3. No sessions (STATELESS), because every request carries a token
 * 4. CSRF is disabled: it protects session/cookie based apps,
 *    a token based stateless API does not need it
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    /** BCrypt password encoder: hashes a password, and matches a raw password against a hash */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf().disable()
                .cors().and()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS).and()
                .authorizeRequests()
                    // login/register must work without a token
                    .antMatchers("/api/auth/**").permitAll()
                    // H2 database console (development only)
                    .antMatchers("/h2-console/**").permitAll()
                    // every other API endpoint needs a login
                    .antMatchers("/api/**").authenticated()
                    // the built React files (index.html, js, css) are open to everyone
                    .anyRequest().permitAll()
                .and()
                .exceptionHandling()
                    // no token / bad token -> send a JSON 401, not an HTML page
                    .authenticationEntryPoint((request, response, ex) -> {
                        response.setStatus(401);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"message\":\"Login karo: token nahi mila ya expire ho gaya\"}");
                    })
                .and()
                // the H2 console opens inside an iframe, so allow same-origin frames
                .headers().frameOptions().sameOrigin()
                .and()
                // run the JWT filter before the standard username/password filter
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
