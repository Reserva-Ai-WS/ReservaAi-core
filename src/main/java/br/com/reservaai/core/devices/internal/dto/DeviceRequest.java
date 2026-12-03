package br.com.reservaai.core.devices.internal.dto;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.LinkedList;

/**
 * Represents the request payload required to register devices.
 *
 * @param deviceCategory the category of the devices to register
 * @param serialNumbers the serial numbers of the devices to register
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Schema(description = "Request payload for registering devices")
public record DeviceRequest(

        @NotNull(message = "Categoria do dispositivo não pode ser nula!")
        @Schema(
                description = "Category of the devices to register",
                example = "TABLET",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        DeviceCategories deviceCategory,

        @NotNull(message = "Número de série do dispositivo não pode ser nulo!")
        @NotEmpty(message = "Número(s) de série(s) do(s) dispositivo(s) está(ão) vazia(s)!")
        @Schema(
                description = "List of serial numbers of the devices to register",
                example = "[\"12345\", \"12346\"]",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LinkedList<@NotBlank(
                message = "Número de série do dispositivo não pode estar vazio!"
        ) @Pattern(
                regexp = "\\d{5}",
                message = "O número de série deve ter exatamente 5 números!"
        ) String> serialNumbers,

        @Schema(
                description = "Desired availability when changing devices: true = available, false = unavailable. "
                        + "When omitted, the current availability is toggled.",
                example = "false"
        )
        Boolean available
) {

    /**
     * Creates a request without an explicit availability.
     *
     * @param deviceCategory the category of the devices
     * @param serialNumbers  the serial numbers of the devices
     */
    public DeviceRequest(DeviceCategories deviceCategory, LinkedList<String> serialNumbers) {
        this(deviceCategory, serialNumbers, null);
    }
}
