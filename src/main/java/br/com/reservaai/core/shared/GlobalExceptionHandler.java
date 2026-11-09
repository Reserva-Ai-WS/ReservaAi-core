package br.com.reservaai.core.shared;

import br.com.reservaai.core.shared.exceptions.ConflictException;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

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

        ErrorResponse error = new ErrorResponse(
                status.value(),
                "Requisição inválida!",
                exception.getMessage(),
                request.getRequestURI(),
                LocalDateTime.now()
        );

        return ResponseEntity.status(status).body(error);
    }
}
