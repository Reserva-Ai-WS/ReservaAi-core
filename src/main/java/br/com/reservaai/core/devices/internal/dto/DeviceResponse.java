package br.com.reservaai.core.devices.internal.dto;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Represents the response payload returned for a device.
 *
 * @param id the unique identifier of the device
 * @param deviceCategory the category of the device
 * @param serialNumber the serial number of the device
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Schema(description = "Response payload containing device information")
public record DeviceResponse(

        @Schema(
                description = "Unique identifier of the device",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID id,

        @Schema(
                description = "Category of the device",
                example = "TABLET",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        DeviceCategories deviceCategory,

        @Schema(
                description = "Serial number of the device",
                example = "TAB001",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String serialNumber,

        @Schema(
                description = "Whether the device is currently available for reservation",
                example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        boolean available
) {
}