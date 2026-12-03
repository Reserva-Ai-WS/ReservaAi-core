package br.com.reservaai.core.identity.internal.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Login settings ({@code security.login.*}).
 *
 * @param trustForwardedFor whether the client address comes from the {@code X-Forwarded-For} header
 *                          (set by the front-end server that calls this API); keep it {@code false}
 *                          when the API can be reached directly by clients
 *
 * @since v1.0
 */
@ConfigurationProperties(prefix = "security.login")
public record LoginProperties(boolean trustForwardedFor) {
}
