package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.DeviceApi;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.exceptions.DeviceAlreadyExistsException;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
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

    /**
     * Checks whether a device exists with the given identifier.
     *
     * @param id Unique identifier of the device.
     * @return {@code true} if a device with the given id exists, {@code false} otherwise.
     */
    @Override
    public boolean exists(UUID id) {
        return repository.existsById(id);
    }

    /**
     * Counts the registered devices of a category.
     *
     * @param deviceCategories the device category name, case-insensitive
     * @return the number of devices in the category, or {@code 0} if the name is not a valid category
     */
    @Override
    @Transactional(readOnly = true)
    public long countByDeviceCategories(String deviceCategories) {
        DeviceCategories parsed;
        try {
            parsed = DeviceCategories.valueOf(deviceCategories.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return 0;
        }
        return repository.countByDeviceCategories(parsed);
    }

    /**
     * Registers a new device if its serial number is not already registered.
     *
     * @param request the data required to create the device
     * @return a response containing the created device and its resource URI
     * @throws DeviceAlreadyExistsException if a device with the given serial number already exists
     */
    @Transactional
    public ResponseEntity<List<DeviceResponse>> create(DeviceRequest request) {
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
     * Removes devices matching the provided serial numbers and device category.
     *
     * @param request the data containing the serial numbers and device category of the devices to remove
     * @throws NotFoundException if one or more serial numbers do not match existing devices in the specified category
     */
    @Transactional
    public void remove(DeviceRequest request) {
        List<Device> devices = repository.findAllBySerialNumberInAndDeviceCategories(request.serialNumbers(), request.deviceCategory());

        List<String> serialNumbersFound = devices.stream().map(Device::getSerialNumber).toList();

        Set<String> missingSerialNumbers = new HashSet<>(request.serialNumbers());
        serialNumbersFound.forEach(missingSerialNumbers::remove);

        if (!missingSerialNumbers.isEmpty()) {
            throw new NotFoundException("Dispositivos não encontrados: " + missingSerialNumbers);
        }

        repository.deleteAllBySerialNumberInAndDeviceCategories(request.serialNumbers(), request.deviceCategory());
    }

}
