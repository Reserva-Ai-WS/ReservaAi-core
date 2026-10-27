package br.com.reservaai.core.devices.internal.controller;

import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller responsible for managing device endpoints.
 * <p>
 * Exposes HTTP endpoints for creating and managing devices.
 * Requests are delegated to {@link DeviceService} for processing.
 * </p>
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
@Tag(name = "Devices", description = "Endpoints for managing devices")
public class DeviceController {
    private final DeviceService service;

    /**
     * Creates a new device.
     *
     * @param request the validated data required to create the device
     * @return a {@link ResponseEntity} containing the created device response
     */
    @Operation(
            summary = "Create a device",
            description = "Creates a new device using the provided request data."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Device created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping
    public ResponseEntity<List<DeviceResponse>> create(@RequestBody @Valid @Parameter(
            description = "Device data required for creation", required = true) DeviceRequest request) {
        return service.create(request);
    }

    /**
     * Removes devices matching the provided serial numbers and device category.
     *
     * @param request the data containing the serial numbers and device category of the devices to remove
     * @return a {@link ResponseEntity} with HTTP 204 No Content if the devices are successfully removed
     * @throws br.com.reservaai.core.shared.exceptions.NotFoundException if one or more serial numbers do not match existing devices in the specified category
     */
    @Operation(summary = "Remove devices", description = "Removes devices by their serial numbers and category.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Devices successfully removed"),
            @ApiResponse(responseCode = "404", description = "One or more devices were not found")
    })
    @DeleteMapping()
    public ResponseEntity<Void> remove(@RequestBody @Valid @Parameter
            (description = "Serial numbers and category of the devices to remove", required = true) DeviceRequest request) {
        service.remove(request);

        return ResponseEntity.noContent().build();
    }

}
