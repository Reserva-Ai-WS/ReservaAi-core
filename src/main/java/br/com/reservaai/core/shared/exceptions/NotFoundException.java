package br.com.reservaai.core.shared.exceptions;

/**
 * Exception thrown when a requested resource does not exist the current state of a resource,
 * such as registering data that already exists.
 * Handled globally by {@link br.com.reservaai.core.shared.GlobalExceptionHandler}
 * and converted into an HTTP 404 (Not Found) response.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public class NotFoundException extends RuntimeException {
    /**
     * Creates the exception with a message describing the missing resource.
     *
     * @param message the detail message
     */
    public NotFoundException(String message) {
        super(message);
    }
}
