package br.com.reservaai.core.shared;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Writes an {@link ErrorResponse} straight into the servlet response.
 * Used by the security filters, which run before the controllers and cannot rely on {@link GlobalExceptionHandler}.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public final class ErrorResponses {

    private ErrorResponses() {
    }

    /**
     * Writes the error as JSON with the same fields as {@link ErrorResponse}.
     *
     * @param response the response to write to
     * @param status   the HTTP status of the error
     * @param error    a short title for the error
     * @param message  a detailed description of the error
     * @param path     the endpoint that caused the error
     * @throws IOException if the response cannot be written
     */
    public static void write(HttpServletResponse response, HttpStatus status, String error,
                             String message, String path) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"status\":" + status.value()
                + ",\"error\":" + json(error)
                + ",\"message\":" + json(message)
                + ",\"path\":" + json(path)
                + ",\"dateAndTime\":" + json(LocalDateTime.now().toString())
                + "}");
    }

    private static String json(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }
}
