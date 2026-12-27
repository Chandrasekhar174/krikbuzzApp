package com.krikbuzz;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebCorsConfig implements WebMvcConfigurer {
    @Value("${app.frontend-origins:http://localhost:5173}") private String origins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] allowed = Arrays.stream(origins.split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new);
        registry.addMapping("/api/**")
            .allowedOriginPatterns(allowed)
            .allowedMethods("GET", "POST", "OPTIONS")
            .allowedHeaders("Authorization", "Content-Type")
            .maxAge(3600);
    }
}
