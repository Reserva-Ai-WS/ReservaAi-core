package br.com.reservaai.core.identity.internal.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * CORS settings of the API ({@code security.cors.*}).
 *
 * @param allowedOrigins front-end origins allowed to call the API from the browser
 *                       (e.g. {@code http://localhost:3000}); empty means no cross-origin call is allowed
 *
 * @since v1.0
 */
@ConfigurationProperties(prefix = "security.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null
                ? List.of()
                : allowedOrigins.stream().map(String::trim).filter(origin -> !origin.isEmpty()).toList();
    }
}
