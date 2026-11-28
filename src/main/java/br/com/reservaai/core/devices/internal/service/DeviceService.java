package br.com.reservaai.core.devices.internal.service;

import org.springframework.security.access.prepost.PreAuthorize;
import br.com.reservaai.core.devices.DeviceApi;
import br.com.reservaai.core.devices.DeviceRemovalGuard;
import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.exceptions.DeviceAlreadyExistsException;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.*;

/**
 * Service responsible for managing device-related business operations.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Service
@RequiredArgsConstructor
public class DeviceService implements DeviceApi {

    private final DeviceRepository repository;
    private final DeviceMapper mapper;
    private final UserApi userApi;
    private final List<DeviceRemovalGuard> removalGuards;

    /**
     * Checks whether a device exists with the given identifier.
     *
     * @param id Unique identifier of the device.
     * @return {@code true} if a device with the given id exists, {@code false} otherwise.
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    public boolean exists(UUID id) {
        return repository.existsById(id);
    }

    /**
     * Checks whether the text is the name of a registered device category.
     *
     * @param category the category name, case-insensitive and ignoring surrounding spaces
     * @return {@code true} if the category exists
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    public boolean isValidCategory(String category) {
        if (category == null) {
            return false;
        }
        try {
            DeviceCategories.valueOf(category.trim().toUpperCase());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Counts the devices of a category that can be reserved, that is, the ones marked as available.
     * Devices marked as unavailable are not part of the stock offered to reservations.
     *
     * @param deviceCategories the device category name, case-insensitive
     * @return the number of available devices in the category, or {@code 0} if the name is not a valid category
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public long countByDeviceCategories(String deviceCategories) {
        DeviceCategories parsed;
        try {
            parsed = DeviceCategories.valueOf(deviceCategories.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return 0;
        }
        return repository.countByDeviceCategoriesAndDeviceAvailability(parsed, DeviceAvailability.AVAILABLE);
    }

    /**
     * Checks that the user's role may manage devices of the given category (RN-15/RN-29).
     * <p>
     * {@code WEG} manages notebooks and headphones, {@code MANAGEMENT} manages tablets
     * and {@code ADMIN} manages every category. Any other role is refused.
     *
     * @param username the username of the authenticated user
     * @param category the category of the devices being created or removed
     * @throws ForbiddenException if the role cannot manage the category
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    public void assertCanManageCategory(String username, DeviceCategories category) {
        String role = userApi.findByRole(username);

        boolean allowed = switch (role) {
            case "ADMIN" -> true;
            case "WEG" -> category == DeviceCategories.NOTEBOOK || category == DeviceCategories.HEADPHONE;
            case "MANAGEMENT" -> category == DeviceCategories.TABLET;
            default -> false;
        };

        if (!allowed) {
            throw new ForbiddenException("Seu perfil não pode gerenciar dispositivos dessa categoria");
        }
    }

    /**
     * Registers a new device if its serial number is not already registered.
     *
     * @param request the data required to create the device
     * @return a response containing the created device and its resource URI
     * @throws DeviceAlreadyExistsException if a device with the given serial number already exists
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional
    public ResponseEntity<List<DeviceResponse>> create(DeviceRequest request) {
        if (new HashSet<>(request.serialNumbers()).size() != request.serialNumbers().size()) {
            throw new DeviceAlreadyExistsException("A lista contém códigos de série repetidos!");
        }

        Set<String> existingSerialNumbers = repository.findExistingSerialNumbers(request.serialNumbers());

        if (!existingSerialNumbers.isEmpty()) {
            if (existingSerialNumbers.size() == 1) {
                throw new DeviceAlreadyExistsException("Dispositivo com código de série: " + existingSerialNumbers + " já foi cadastrado!");
            }

            throw new DeviceAlreadyExistsException("Dispositivos com códigos de séries: " + existingSerialNumbers + " já estão cadastrados!");
        }

        List<Device> saved = repository.saveAll(mapper.toEntities(request));

        URI uri = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .build()
                .toUri();

        return ResponseEntity.created(uri).body(saved.stream().map(mapper::toResponse).toList());
    }
    /**
     * Retrieves all registered devices.
     *
     * @return the list of all devices mapped to response DTOs
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<DeviceResponse> listAll()
    {
        return mapper.toResponseList(repository.findAll());
    }

    /**
     * Toggles the availability of the devices matching the provided serial numbers.
     * <p>
     * Only users with the {@code MANAGEMENT} or {@code WEG} role can change availability.
     * Each role has restricted categories: {@code MANAGEMENT} cannot change notebooks or
     * headphones, and {@code WEG} cannot change tablets.
     *
     * @param username the username of the authenticated user performing the change
     * @param request the data containing the serial numbers of the devices to update
     * @return the updated devices mapped to response DTOs
     * @throws ForbiddenException if the user's role is not allowed to change the availability,
     *                            either in general or for one of the requested device categories
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional
    public List<DeviceResponse> changeAvailability(String username, DeviceRequest request)
    {
        String role = userApi.findByRole(username);

        if (!role.equals("MANAGEMENT") && !role.equals("WEG"))
        {
            throw new ForbiddenException("Seu perfil não pode alterar a disponibilidade do dispositivo");
        }

        List<Device> devices = repository.findAllBySerialNumberIn(request.serialNumbers());

        Set<String> missingSerialNumbers = new HashSet<>(request.serialNumbers());
        devices.forEach(device -> missingSerialNumbers.remove(device.getSerialNumber()));
        if (!missingSerialNumbers.isEmpty()) {
            throw new NotFoundException("Dispositivos não encontrados: " + missingSerialNumbers);
        }

        Map<DeviceCategories, Long> becomingUnavailable = new EnumMap<>(DeviceCategories.class);

        for (Device device : devices)
        {
            boolean managementBlocked = role.equals("MANAGEMENT")
                    && (device.getDeviceCategories() == DeviceCategories.NOTEBOOK
                    || device.getDeviceCategories() == DeviceCategories.HEADPHONE);

            boolean wegBlocked = role.equals("WEG")
                    && device.getDeviceCategories() == DeviceCategories.TABLET;

            if (managementBlocked || wegBlocked)
            {
                throw new ForbiddenException("Seu perfil não pode alterar a disponibilidade desse dispositivo");
            }

            boolean wasAvailable = device.getDeviceAvailability() == DeviceAvailability.AVAILABLE;

            if (request.deviceCategory() != null && device.getDeviceCategories() != request.deviceCategory()) {
                throw new NotFoundException("O dispositivo " + device.getSerialNumber()
                        + " não pertence à categoria " + request.deviceCategory());
            }

            if (request.available() != null) {
                device.setDeviceAvailability(request.available()
                        ? DeviceAvailability.AVAILABLE
                        : DeviceAvailability.UNAVAILABLE);
            } else {
                device.setDeviceAvailability(
                        device.getDeviceAvailability() == DeviceAvailability.AVAILABLE
                                ? DeviceAvailability.UNAVAILABLE
                                : DeviceAvailability.AVAILABLE
                );
            }

            if (wasAvailable && device.getDeviceAvailability() == DeviceAvailability.UNAVAILABLE) {
                becomingUnavailable.merge(device.getDeviceCategories(), 1L, Long::sum);
            }
        }

        becomingUnavailable.forEach((category, count) -> {
            long remaining = repository.countByDeviceCategoriesAndDeviceAvailability(
                    category, DeviceAvailability.AVAILABLE) - count;
            guards().forEach(guard -> guard.ensureStockCanBeReduced(category.name(), remaining));
        });

        return mapper.toResponseList(repository.saveAll(devices));
    }

    /**
     * Removes devices matching the provided serial numbers and device category.
     *
     * @param request the data containing the serial numbers and device category of the devices to remove
     * @throws NotFoundException if one or more serial numbers do not match existing devices in the specified category
     * @throws org.springframework.web.server.ResponseStatusException HTTP 400 if active reservations depend on the devices
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional
    public void remove(DeviceRequest request) {
        List<Device> devices = repository.findAllBySerialNumberInAndDeviceCategories(request.serialNumbers(), request.deviceCategory());

        List<String> serialNumbersFound = devices.stream().map(Device::getSerialNumber).toList();

        Set<String> missingSerialNumbers = new HashSet<>(request.serialNumbers());
        serialNumbersFound.forEach(missingSerialNumbers::remove);

        if (!missingSerialNumbers.isEmpty()) {
            throw new NotFoundException("Dispositivos não encontrados: " + missingSerialNumbers);
        }

        long removedAvailable = devices.stream()
                .filter(device -> device.getDeviceAvailability() == DeviceAvailability.AVAILABLE)
                .count();
        long remaining = repository.countByDeviceCategoriesAndDeviceAvailability(
                request.deviceCategory(), DeviceAvailability.AVAILABLE) - removedAvailable;
        removalGuards.forEach(guard -> guard.ensureStockCanBeReduced(request.deviceCategory().name(), remaining));

        repository.deleteAllBySerialNumberInAndDeviceCategories(request.serialNumbers(), request.deviceCategory());
    }

    private List<DeviceRemovalGuard> guards() {
        return removalGuards == null ? List.of() : removalGuards;
    }
}
