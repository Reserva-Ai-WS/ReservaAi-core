package br.com.reservaai.core.shared;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.regex.Pattern;

/**
 * Reads, from the current HTTP request, the front-end address the person is using
 * (header {@value #HEADER}, sent by the Next.js server, e.g. {@code http://localhost:3001}).
 * <p>
 * It only normalizes and sanity-checks the value. Whether the address is trusted is decided
 * by the notification module, which compares it with its list of allowed origins.
 * </p>
 *
 * @since v1.0
 */
public final class RequestOrigin {

    /** Header with the front-end address. */
    public static final String HEADER = "X-App-Origin";

    private static final Pattern ORIGIN = Pattern.compile("^https?://[A-Za-z0-9.-]{1,200}(:\\d{1,5})?$");

    private RequestOrigin() {
    }

    /**
     * Origin of the current request.
     *
     * @return the origin (scheme, host and optional port, without trailing slash), or {@code null}
     *         when there is no request, no header or the value is not a valid origin
     */
    public static String current() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String value = request.getHeader(HEADER);
        if (value == null) {
            return null;
        }
        value = value.trim().replaceAll("/+$", "");
        return ORIGIN.matcher(value).matches() ? value : null;
    }
}
