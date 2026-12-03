package br.com.reservaai.core.shared.exceptions;

/**
 * Exception thrown when the request conflicts with the current state of a resource,
 * such as registering data that already exists.
 * Handled globally by {@link br.com.reservaai.core.shared.GlobalExceptionHandler}
 * and converted into an HTTP 409 (Conflict) response.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public class ConflictException extends RuntimeException {
    /**
     * Creates the exception with a message describing the conflict.
     *
     * @param message the detail message
     */
    public ConflictException(String message) {
        super(message);
    }
}
