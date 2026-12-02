package br.com.reservaai.core.devices.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.LinkedList;

/**
 * Represents the request payload required to change the availability of devices.
 *
 * @param serialNumbers the serial numbers of the devices to update
 * @param available the desired availability; when omitted, the current availability is toggled
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Schema(description = "Request payload for changing devices availability")
public record DeviceAvailabilityRequest(

        @NotNull(message = "Número de série do dispositivo não pode ser nulo!")
        @NotEmpty(message = "Número(s) de série(s) do(s) dispositivo(s) está(ão) vazia(s)!")
        @Schema(
                description = "List of serial numbers of the devices whose availability should change",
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
                description = "Desired availability: true = available, false = unavailable. "
                        + "When omitted, the current availability is toggled.",
                example = "false"
        )
        Boolean available
) {
}
