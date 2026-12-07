package br.com.reservaai.core.shared;

import br.com.reservaai.core.shared.exceptions.ConflictException;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import br.com.reservaai.core.shared.exceptions.PasswordChangeRequiredException;
import br.com.reservaai.core.shared.exceptions.TooManyRequestsException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles the exceptions thrown by any module of the application
 * and converts them into a standard {@link ErrorResponse}.
 * Modules should extend the base exceptions in the shared module
 * (such as {@link NotFoundException} and {@link ConflictException})
 * so they are handled here without the shared module depending on them.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles the case where the user is not found during authentication.
     *
     * @param exception the exception thrown when the user does not exist
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 404 (Not Found)
     */
    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUsernameNotFoundException(
            UsernameNotFoundException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "Username não encontrado!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Handles the case where a requested resource does not exist.
     * Covers {@link NotFoundException} and all its subclasses.
     *
     * @param exception the exception thrown when the resource is not found
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 404 (Not Found)
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleGlobalNotFoundException(
            NotFoundException exception, HttpServletRequest request
    ) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "Recurso não encontrado!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Handles the case where a request conflicts with existing data,
     * such as a duplicated serial number.
     * Covers {@link ConflictException} and all its subclasses.
     *
     * @param exception the exception thrown when a conflict happens
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 409 (Conflict)
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflictException(
            ConflictException exception, HttpServletRequest request
    ) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Conflito!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /**
     * Handles the case where the authenticated user is not allowed to perform the action.
     * Covers {@link ForbiddenException} and all its subclasses.
     *
     * @param exception the exception thrown when access is denied
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 403 (Forbidden)
     */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbiddenException(
            ForbiddenException exception, HttpServletRequest request
    ) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.FORBIDDEN.value(),
                "Acesso negado!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    /**
     * Handles a login with a correct provisional password: the user must choose a new one first.
     *
     * @param exception the exception thrown when the password change is required
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 428 (Precondition Required)
     */
    @ExceptionHandler(PasswordChangeRequiredException.class)
    public ResponseEntity<ErrorResponse> handlePasswordChangeRequired(
            PasswordChangeRequiredException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.PRECONDITION_REQUIRED.value(),
                "Troca de senha obrigatória!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.PRECONDITION_REQUIRED).body(error);
    }

    /**
     * Handles request payloads that fail bean validation.
     * Answers with HTTP 422 when the {@code quantity} field is invalid and with HTTP 400 otherwise.
     *
     * @param exception the exception thrown when validation fails
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 422 (Unprocessable Entity) or 400 (Bad Request)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        boolean invalidQuantity = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .anyMatch(error -> error.getField().equals("quantity"));

        HttpStatus status = invalidQuantity
                ? HttpStatus.UNPROCESSABLE_ENTITY
                : HttpStatus.BAD_REQUEST;

        List<ErrorResponse.FieldError> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new ErrorResponse.FieldError(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();

        ErrorResponse error = new ErrorResponse(
                status.value(),
                "Requisição inválida!",
                fieldErrors.stream()
                        .map(fieldError -> fieldError.field() + ": " + fieldError.message())
                        .collect(Collectors.joining("; ")),
                request.getRequestURI(),
                LocalDateTime.now(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(error);
    }

    /**
     * Handles invalid query or path parameters checked by Bean Validation
     * (for example a blank {@code deviceCategory}). Answers like the reservation rules,
     * with HTTP 422 and the field errors in the same format as the body validation.
     *
     * @param exception the exception with the invalid parameters
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 422 (Unprocessable Entity)
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            HandlerMethodValidationException exception,
            HttpServletRequest request) {

        List<ErrorResponse.FieldError> fieldErrors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new ErrorResponse.FieldError(
                                result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())))
                .toList();

        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
        ErrorResponse error = new ErrorResponse(
                status.value(),
                titleFor(status),
                fieldErrors.stream()
                        .map(ErrorResponse.FieldError::message)
                        .collect(Collectors.joining("; ")),
                request.getRequestURI(),
                LocalDateTime.now(),
                fieldErrors
        );

        return ResponseEntity.status(status).body(error);
    }

    /**
     * Handles business rule violations raised with an explicit HTTP status
     * (for example the 400 and 422 answers of the reservation rules).
     *
     * @param exception the exception carrying the status and the reason
     * @param request   the HTTP request that caused the error
     * @return the error response with the status of the exception
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(
            ResponseStatusException exception, HttpServletRequest request) {

        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.BAD_REQUEST;
        }

        ErrorResponse error = new ErrorResponse(
                status.value(),
                titleFor(status),
                exception.getReason() != null ? exception.getReason() : status.getReasonPhrase(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(status).body(error);
    }

    /**
     * Handles bodies that are missing, malformed or carry an invalid value (such as an unknown enum constant).
     *
     * @param exception the exception thrown when the body cannot be read
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 400 (Bad Request)
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Requisição inválida!",
                "O corpo da requisição está ausente, malformado ou contém um valor inválido.",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Handles database constraint violations, such as a duplicated unique value
     * that slipped past the checks (two simultaneous requests).
     *
     * @param exception the exception thrown by the database layer
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 409 (Conflict)
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Conflito!",
                "A operação conflita com dados já existentes.",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /**
     * Handles wrong credentials sent to the login endpoint.
     *
     * @param exception the exception thrown by the authentication manager
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 401 (Unauthorized)
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(
            BadCredentialsException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.UNAUTHORIZED.value(),
                "Não autorizado!",
                "Usuário ou senha inválidos.",
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    /**
     * Handles too many attempts (for example wrong passwords at login).
     *
     * @param exception the exception with the time the client must wait
     * @param request   the HTTP request that caused the error
     * @return the error response with HTTP status 429 (Too Many Requests) and the {@code Retry-After} header
     */
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorResponse> handleTooManyRequests(
            TooManyRequestsException exception, HttpServletRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "Muitas tentativas!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(exception.getRetryAfterSeconds()))
                .body(error);
    }
    /**
     * Chooses the short title of the error from its HTTP status.
     *
     * @param status the HTTP status of the error
     * @return the title shown in the {@code error} field
     */
    private static String titleFor(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST, UNPROCESSABLE_ENTITY -> "Requisição inválida!";
            case UNAUTHORIZED -> "Não autorizado!";
            case FORBIDDEN -> "Acesso negado!";
            case NOT_FOUND -> "Recurso não encontrado!";
            case CONFLICT -> "Conflito!";
            default -> status.getReasonPhrase();
        };
    }
}
