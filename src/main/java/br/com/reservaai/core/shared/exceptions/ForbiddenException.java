package br.com.reservaai.core.shared.exceptions;

/**
 * Exception thrown when the authenticated user is not allowed
 * to perform the requested action, such as cancelling a reservation
 * that belongs to another user.
 * Handled globally by {@link br.com.reservaai.core.shared.GlobalExceptionHandler}
 * and converted into an HTTP 403 (Forbidden) response.
 *
 * @since v1.0
 * @author Gabriel Behling
 */

public class ForbiddenException extends RuntimeException{

    /**
     * Creates the exception with a message describing why access was denied.
     *
     * @param message the detail message
     */
    public ForbiddenException (String message) {
        super(message);
    }
}
