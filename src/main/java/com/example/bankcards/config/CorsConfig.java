package com.example.bankcards.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:8080}")
    private String[] allowedOrigins;

    @Value("${app.cors.allowed-methods:GET,POST,PUT,DELETE,OPTIONS}")
    private String[] allowedMethods;

    @Value("${app.cors.allowed-headers:*}")
    private String[] allowedHeaders;

    @Value("${app.cors.allow-credentials:true}")
    private boolean allowCredentials;

    @Value("${app.cors.max-age:3600}")
    private long maxAge;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Используем allowedOriginPatterns вместо allowedOrigins
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")  // ← ИЗМЕНЕНО: используем allowedOriginPatterns
                .allowedMethods(allowedMethods)
                .allowedHeaders(allowedHeaders)
                .allowCredentials(allowCredentials)
                .maxAge(maxAge);

        // Для Swagger UI
        registry.addMapping("/swagger-ui/**")
                .allowedOriginPatterns("*")  // ← ИЗМЕНЕНО
                .allowedMethods("GET")
                .allowCredentials(allowCredentials);

        registry.addMapping("/v3/api-docs/**")
                .allowedOriginPatterns("*")  // ← ИЗМЕНЕНО
                .allowedMethods("GET")
                .allowCredentials(allowCredentials);
    }
}