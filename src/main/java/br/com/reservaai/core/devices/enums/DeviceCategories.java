package br.com.reservaai.core.devices.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents the categories available for devices in the system.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Schema(
        description = "Available categories for devices"
)
public enum DeviceCategories {

    @Schema(description = "Tablet device")
    TABLET,

    @Schema(description = "Notebook device")
    NOTEBOOK,

    @Schema(description = "Headphone device")
    HEADPHONE
}