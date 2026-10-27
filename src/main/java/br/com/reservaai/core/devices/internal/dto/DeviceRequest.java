package br.com.reservaai.core.devices.internal.dto;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedList;

/**
 * Represents the request payload required to register a device.
 *
 * @param deviceCategory The category of the device chosen
 * @param serialNumbers All the devices serial numbers
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public record DeviceRequest(
        @NotNull(message = "Categoria do dispositivo não pode ser nula!")
        DeviceCategories deviceCategory,

        @NotNull(message = "Número de série do dispositivo não pode ser nulo!")
        @NotEmpty(message = "Número(s) de série(s) do(s) dispositivo(s) está(ão) vazia(s)!")
        LinkedList<String> serialNumbers
) {
}
