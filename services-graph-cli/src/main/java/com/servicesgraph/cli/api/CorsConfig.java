package com.servicesgraph.cli.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS configuration for the API.
 *
 * <p>Configurable via application.yaml to support different environments
 * (development with Vite on :5173, production with bundled frontend).</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Value("${services-graph.cors.allowed-origins:http://localhost:5173}")
    private String[] allowedOrigins;

    @Value("${services-graph.cors.allowed-methods:GET}")
    private String[] allowedMethods;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods(allowedMethods);
    }
}
