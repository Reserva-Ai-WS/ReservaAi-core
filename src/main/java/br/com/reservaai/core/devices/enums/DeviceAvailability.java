package br.com.reservaai.core.devices.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents the availability states of a device in the system.
 *
 * <ul>
 *   <li>AVAILABLE - Device is available for reservation.</li>
 *   <li>UNAVAILABLE - Device is not available for reservation.</li>
 * </ul>
 *
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Available availability states for devices")
public enum DeviceAvailability
{
    @Schema(description = "Device is available for reservation")
    AVAILABLE,

    @Schema(description = "Device is not available for reservation")
    UNAVAILABLE
}
