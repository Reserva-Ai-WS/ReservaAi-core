package br.com.reservaai.core.reservations.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Units of a device category that are free for the requested period.
 *
 * @param available Number of free units (never negative).
 */
@Schema(description = "Quantity of devices available for the requested period")
public record AvailableDevicesResponse(
        @Schema(
                description = "Number of free units (never negative)",
                example = "12",
                minimum = "0",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        int available
) {
}
