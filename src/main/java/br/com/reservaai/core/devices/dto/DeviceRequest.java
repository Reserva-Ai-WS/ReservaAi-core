package br.com.reservaai.core.devices.dto;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Represents the request payload required to register a device.
 *
 * @param deviceCategory The category of the device
 * @param serialNumber   The device's serial number
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public record DeviceRequest(
        @NotNull(message = "Categoria do dispositivo não pode ser nula!")
        DeviceCategories deviceCategory,

        @NotNull(message = "Número de série do dispositivo não pode ser nulo!")
        @NotBlank(message = "Número de série do dispositivo está vazia!")
        String serialNumber
) {
}
