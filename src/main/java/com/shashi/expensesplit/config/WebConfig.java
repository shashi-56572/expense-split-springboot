package com.shashi.expensesplit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS (Cross-Origin Resource Sharing) ki setting.
 *
 * Problem: development me React 5173 port par chalta hai aur Spring 8080 par.
 * Browser ke liye ye "do alag origin" hain, isliye browser API call block kar deta hai.
 * Solution: Spring ko bolo ki 5173 se aane wali request allow kare.
 *
 * Production me ye zaroorat nahi padti kyunki build ki hui React files
 * Spring ke andar se hi serve hoti hain (same origin).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173", "http://127.0.0.1:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
    }
}
