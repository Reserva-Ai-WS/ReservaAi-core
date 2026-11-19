package br.com.reservaai.core.shared.exceptions;

/**
 * Exception thrown when a client made too many attempts in a short time, such as wrong passwords at login.
 * Handled globally by {@link br.com.reservaai.core.shared.GlobalExceptionHandler} and converted into an
 * HTTP 429 (Too Many Requests) response with the {@code Retry-After} header.
 *
 * @since v1.0
 */
public class TooManyRequestsException extends RuntimeException {

    private final long retryAfterSeconds;

    /**
     * Creates the exception.
     *
     * @param message           the detail message
     * @param retryAfterSeconds how many seconds the client must wait before trying again
     */
    public TooManyRequestsException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /**
     * @return how many seconds the client must wait before trying again
     */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
