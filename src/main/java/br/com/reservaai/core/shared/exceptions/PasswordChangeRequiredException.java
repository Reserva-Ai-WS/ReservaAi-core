package br.com.reservaai.core.shared.exceptions;

/**
 * Thrown when the credentials are correct but the account still uses the provisional password,
 * so the user has to choose a new one before getting access.
 * Handled globally by {@link br.com.reservaai.core.shared.GlobalExceptionHandler} as HTTP 428.
 *
 * @since v1.0
 */
public class PasswordChangeRequiredException extends RuntimeException {

    /**
     * Creates the exception with a message explaining that the password must be changed.
     *
     * @param message the detail message
     */
    public PasswordChangeRequiredException(String message) {
        super(message);
    }
}
