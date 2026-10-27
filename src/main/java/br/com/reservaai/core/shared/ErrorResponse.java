package br.com.reservaai.core.shared;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Standard error response returned by the API.
 *
 * @param https       the HTTP status code
 * @param error       a short title for the error
 * @param message     a detailed description of the error
 * @param path        the endpoint that caused the error
 * @param dateAndTime when the error happened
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
        Integer https,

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
        LocalDateTime dateAndTime
) {
}
