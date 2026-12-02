package br.com.reservaai.core.devices.internal.controller;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.dto.DeviceAvailabilityRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceCreationRequest;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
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
     * @return a {@link ResponseEntity} containing the created devices and the location of the first one
     */
    @Operation(
            summary = "Create a device",
            description = "Creates a new device using the provided request data."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Device created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data (serial numbers must have exactly 5 digits)"),
            @ApiResponse(responseCode = "403", description = "The user's profile cannot manage devices of this category"),
            @ApiResponse(responseCode = "409", description = "One or more serial numbers are already registered"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping
    public ResponseEntity<List<DeviceResponse>> create(Authentication authentication,
            @RequestBody @Valid @Parameter(
            description = "Device data required for creation", required = true) DeviceCreationRequest request) {
        service.assertCanManageCategory(authentication.getName(), request.deviceCategory());

        List<DeviceResponse> created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getFirst().id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /**
     * Toggles the availability of the devices matching the provided serial numbers.
     *
     * @param authentication the authentication of the user making the request
     * @param request the data containing the serial numbers of the devices whose availability should change
     * @return a {@link ResponseEntity} containing the updated devices
     * @throws br.com.reservaai.core.shared.exceptions.ForbiddenException if the user's profile is not allowed to change the availability of the devices
     */
    @Operation(
            summary = "Change devices availability",
            description = "Toggles the availability (AVAILABLE/UNAVAILABLE) of the devices matching the provided serial numbers. " +
                    "Only MANAGEMENT and WEG profiles can perform this operation, and each profile has restricted device categories."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Devices availability successfully changed"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid authentication"),
            @ApiResponse(responseCode = "403", description = "The user's profile is not allowed to change the availability of these devices"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PatchMapping
    public ResponseEntity<List<DeviceResponse>> changeAvailability(
            Authentication authentication,
            @RequestBody @Valid @Parameter(
                    description = "Serial numbers of the devices whose availability should be changed",
                    required = true) DeviceAvailabilityRequest request)
    {
        String username = authentication.getName();
        return ResponseEntity.ok(service.changeAvailability(username, request));
    }

    /**
     * Lists all registered devices.
     *
     * @return a {@link ResponseEntity} containing all registered devices
     */
    @Operation(
            summary = "List all devices",
            description = "Retrieves all registered devices from the platform."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Devices successfully retrieved"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping
    public ResponseEntity<List<DeviceResponse>> listAll()
    {
        return ResponseEntity.ok(service.listAll());
    }

    /**
     * Removes devices matching the provided serial numbers and device category.
     *
     * @param deviceCategory the category of the devices to remove
     * @param serialNumbers the serial numbers of the devices to remove
     * @return a {@link ResponseEntity} with HTTP 204 No Content if the devices are successfully removed
     * @throws br.com.reservaai.core.shared.exceptions.NotFoundException if one or more serial numbers do not match existing devices in the specified category
     */
    @Operation(summary = "Remove devices", description = "Removes devices by their serial numbers and category.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Devices successfully removed"),
            @ApiResponse(responseCode = "400", description = "Active reservations depend on the devices"),
            @ApiResponse(responseCode = "403", description = "The user's profile cannot manage devices of this category"),
            @ApiResponse(responseCode = "404", description = "One or more devices were not found")
    })
    @DeleteMapping()
    public ResponseEntity<Void> remove(Authentication authentication,
            @RequestParam @Parameter(description = "Category of the devices to remove", required = true)
            DeviceCategories deviceCategory,
            @RequestParam @Parameter(description = "Serial numbers of the devices to remove", required = true)
            List<String> serialNumbers) {
        service.assertCanManageCategory(authentication.getName(), deviceCategory);
        service.remove(deviceCategory, serialNumbers);

        return ResponseEntity.noContent().build();
    }

}
