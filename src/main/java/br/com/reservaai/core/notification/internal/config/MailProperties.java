package br.com.reservaai.core.notification.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * E-mail settings of the notification module ({@code app.mail.*}).
 * The SMTP connection itself is configured by Spring Boot under {@code spring.mail.*}.
 *
 * @param enabled  when {@code false} nothing is sent, the e-mail is only logged
 * @param from     the sender address shown to the user
 * @param fromName the sender name shown to the user
 * @param loginUrl the front-end address linked in the e-mails
 *
 * @since v1.0
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(boolean enabled, String from, String fromName, String loginUrl) {

    public MailProperties {
        fromName = (fromName == null || fromName.isBlank()) ? "Reserva Aí" : fromName;
        loginUrl = (loginUrl == null || loginUrl.isBlank()) ? "http://localhost:3000/login" : loginUrl;
    }
}
