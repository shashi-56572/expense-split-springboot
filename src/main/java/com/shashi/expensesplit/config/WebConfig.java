package com.shashi.expensesplit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS (Cross-Origin Resource Sharing) settings.
 *
 * Problem: in development React runs on port 5173 and Spring on 8080.
 * For the browser these are two different origins, so it blocks the API call.
 * Solution: tell Spring to allow requests coming from 5173.
 *
 * Production does not need this: the built React files are served
 * by Spring itself, so both are the same origin.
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
