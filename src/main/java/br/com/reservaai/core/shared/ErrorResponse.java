package br.com.reservaai.core.shared;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Standard error response returned by the API.
 *
 * @param status      the HTTP status code
 * @param error       a short title for the error
 * @param message     a detailed description of the error
 * @param path        the endpoint that caused the error
 * @param dateAndTime when the error happened
 * @param errors      the invalid fields, present only when the request failed validation
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Schema(description = "Standard error payload returned when a request fails")
public record ErrorResponse(

        @Schema(
                description = "HTTP status code of the error",
                example = "404",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer status,

        @Schema(
                description = "Short title describing the error",
                example = "Recurso não encontrado!",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String error,

        @Schema(
                description = "Detailed message explaining the cause of the error",
                example = "Dispositivos não encontrados: [SN-12345]",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String message,

        @Schema(
                description = "Endpoint path that generated the error",
                example = "/api/v1/devices",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String path,

        @Schema(
                description = "Date and time when the error occurred",
                example = "2026-10-27T13:09:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime dateAndTime,

        @Schema(description = "Invalid fields of the request, sent only for validation errors")
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        List<FieldError> errors
) {

    /**
     * Creates an error response without field errors.
     *
     * @param status      the HTTP status code
     * @param error       a short title for the error
     * @param message     a detailed description of the error
     * @param path        the endpoint that caused the error
     * @param dateAndTime when the error happened
     */
    public ErrorResponse(Integer status, String error, String message, String path, LocalDateTime dateAndTime) {
        this(status, error, message, path, dateAndTime, List.of());
    }

    /**
     * A field that failed validation.
     *
     * @param field   the name of the field in the request body
     * @param message why the value is invalid
     */
    @Schema(description = "A request field that failed validation")
    public record FieldError(
            @Schema(description = "Name of the invalid field", example = "email") String field,
            @Schema(description = "Why the value is invalid", example = "O email informado é inválido") String message
    ) {
    }
}
