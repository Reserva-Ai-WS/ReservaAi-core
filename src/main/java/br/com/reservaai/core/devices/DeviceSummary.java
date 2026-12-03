package br.com.reservaai.core.devices;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Device data shared with other modules.
 *
 * @param id             the device's ID
 * @param deviceCategory the device's category
 * @param serialNumber   the device's serial number
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public record DeviceSummary(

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
        String serialNumber
) {
}
