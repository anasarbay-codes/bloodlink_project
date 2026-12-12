package com.blood.bloodlink.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.web.cors.*;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class CorsConfig {
    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${APP_CORS_ALLOWED_ORIGINS}") String origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins(origins));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        var contactShare = new CorsConfiguration(cors);
        contactShare.setAllowedMethods(List.of("GET", "PUT", "DELETE", "OPTIONS"));
        source.registerCorsConfiguration("/api/interactions/{id}/contact-share", contactShare);
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    static List<String> origins(String list) {
        List<String> parsed = Arrays.stream(list.split(",", -1)).map(String::strip).distinct().toList();
        for (String value : parsed) {
            java.net.URI uri = java.net.URI.create(value);
            if (!List.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || !uri.getRawPath().isEmpty()
                    || uri.getRawQuery() != null || uri.getRawFragment() != null) {
                throw new IllegalArgumentException("Configurer des origines HTTP(S) exactes.");
            }
        }
        return parsed;
    }
}
