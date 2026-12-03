package br.com.reservaai.core.shared;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Puts the request id and the logged-in user (masked) in the log context (MDC), so every log line of a
 * request can be found together. The id comes from the {@code X-Request-Id} header when it is valid,
 * otherwise a new one is created, and it is sent back in the same header.
 * <p>
 * It runs after the Spring Security filters, so the user is already known.
 * </p>
 *
 * @since v1.0
 */
@Component
class RequestLogContextFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Request-Id";
    static final String REQUEST_ID = "requestId";
    static final String USER = "user";

    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = requestId(request.getHeader(HEADER));
        MDC.put(REQUEST_ID, requestId);
        currentUser().ifPresent(user -> MDC.put(USER, user));
        response.setHeader(HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(REQUEST_ID);
            MDC.remove(USER);
        }
    }

    private static String requestId(String header) {
        if (header != null && VALID_ID.matcher(header).matches()) {
            return header;
        }
        return UUID.randomUUID().toString();
    }

    private static java.util.Optional<String> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.ofNullable(authentication.getName()).map(RequestLogContextFilter::mask);
    }

    /**
     * Hides most of the username so the log does not carry personal data: only the first character
     * and, for e-mails, the domain are kept.
     *
     * @param username the e-mail or registration of the user
     * @return the masked username, such as {@code j***@empresa.com} or {@code 1***}
     */
    static String mask(String username) {
        if (username.isBlank()) {
            return "***";
        }
        int at = username.indexOf('@');
        return username.charAt(0) + "***" + (at > 0 ? username.substring(at) : "");
    }
}
