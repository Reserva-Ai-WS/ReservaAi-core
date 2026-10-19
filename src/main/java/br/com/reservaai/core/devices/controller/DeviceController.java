package br.com.reservaai.core.devices.controller;

import br.com.reservaai.core.devices.dto.DeviceRequest;
import br.com.reservaai.core.devices.dto.DeviceResponse;
import br.com.reservaai.core.devices.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

}
