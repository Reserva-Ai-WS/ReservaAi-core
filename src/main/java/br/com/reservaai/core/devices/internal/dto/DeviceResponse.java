package br.com.reservaai.core.devices.internal.dto;

import br.com.reservaai.core.devices.enums.DeviceCategories;

import java.util.UUID;

/**
 * Represents the generalized response payload.
 *
 * @param id The device's ID
 * @param deviceCategory The category of the device
 * @param serialNumber   The device's serial number
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public record DeviceResponse(
        UUID id,
        DeviceCategories deviceCategory,
        String serialNumber
) {
}
