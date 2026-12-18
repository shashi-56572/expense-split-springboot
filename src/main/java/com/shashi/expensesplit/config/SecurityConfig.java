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
 * Poore app ki security setting.
 *
 * Yahan 4 important decisions hain:
 * 1. /api/auth/** khula hai (login/register ke liye token chahiye hi nahi)
 * 2. Baaki /api/** ke liye valid JWT chahiye
 * 3. Session nahi rakhte (STATELESS) kyunki har request me token aata hai
 * 4. CSRF band kiya hai - CSRF session/cookie wali apps ke liye hota hai,
 *    token wali stateless API me iski zaroorat nahi
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    /** BCrypt password encoder: password ko hash karta hai aur hash se match karta hai */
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
                    // login/register bina token ke chalne chahiye
                    .antMatchers("/api/auth/**").permitAll()
                    // H2 database console (sirf development me kaam aata hai)
                    .antMatchers("/h2-console/**").permitAll()
                    // baaki saare API endpoints ke liye login zaroori
                    .antMatchers("/api/**").authenticated()
                    // React ki build hui files (index.html, js, css) sabke liye khuli
                    .anyRequest().permitAll()
                .and()
                .exceptionHandling()
                    // Token nahi hai / galat hai to JSON me 401 bhejo (HTML page nahi)
                    .authenticationEntryPoint((request, response, ex) -> {
                        response.setStatus(401);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"message\":\"Login karo: token nahi mila ya expire ho gaya\"}");
                    })
                .and()
                // H2 console iframe me khulta hai, isliye same origin frame allow kiya
                .headers().frameOptions().sameOrigin()
                .and()
                // JWT filter ko standard username/password filter se pehle chalao
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
