package br.com.reservaai.core.notification.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * E-mail settings of the notification module ({@code app.mail.*}).
 * The SMTP connection itself is configured by Spring Boot under {@code spring.mail.*}.
 *
 * @param enabled        when {@code false} nothing is sent, the e-mail is only logged
 * @param from           the sender address shown to the user
 * @param fromName       the sender name shown to the user
 * @param loginUrl       the default front-end address linked in the e-mails
 * @param allowedOrigins front-end origins the e-mail links may point to (e.g. {@code http://localhost:3001})
 * @param logBody        when {@code true} and sending is disabled, the e-mail body is written to the log;
 *                       meant only for local development, because the body may carry passwords and codes
 *
 * @since v1.0
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(boolean enabled, String from, String fromName, String loginUrl,
                             List<String> allowedOrigins, boolean logBody) {

    public MailProperties {
        fromName = (fromName == null || fromName.isBlank()) ? "Reserva Aí" : fromName;
        loginUrl = (loginUrl == null || loginUrl.isBlank()) ? "http://localhost:3000/login" : loginUrl;
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }

    /**
     * Link of the login page for the front-end the person is using.
     * <p>
     * The origin is used only when it is on the allowed list; otherwise (or when it is absent)
     * the default {@link #loginUrl()} is returned. This stops a forged origin from putting a
     * foreign site in an official e-mail.
     * </p>
     *
     * @param origin the origin sent by the front-end; may be {@code null}
     * @return the login page link for the e-mail button
     */
    public String loginUrlFor(String origin) {
        if (origin == null || origin.isBlank()) {
            return loginUrl;
        }
        String wanted = normalize(origin);
        boolean allowed = allowedOrigins.stream().map(MailProperties::normalize).anyMatch(wanted::equals);
        if (!allowed) {
            return loginUrl;
        }
        String path = URI.create(loginUrl).getPath();
        return origin.trim().replaceAll("/+$", "") + ((path == null || path.isEmpty()) ? "/login" : path);
    }

    private static String normalize(String origin) {
        return origin.trim().replaceAll("/+$", "").toLowerCase(Locale.ROOT);
    }
}
