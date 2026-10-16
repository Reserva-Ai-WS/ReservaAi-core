package br.com.reservaai.core.devices.service;

import br.com.reservaai.core.devices.dto.DeviceRequest;
import br.com.reservaai.core.devices.dto.DeviceResponse;
import br.com.reservaai.core.devices.entity.Device;
import br.com.reservaai.core.devices.exceptions.DeviceAlreadyExistsException;
import br.com.reservaai.core.devices.mapper.DeviceMapper;
import br.com.reservaai.core.devices.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Service responsible for managing device-related business operations.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Service
@RequiredArgsConstructor
public class DeviceService {
    private final DeviceRepository repository;
    private final DeviceMapper mapper;

    /**
     * Registers a new device if its serial number is not already registered.
     *
     * @param request the data required to create the device
     * @return a response containing the created device and its resource URI
     * @throws DeviceAlreadyExistsException if a device with the given serial number already exists
     */
    @Transactional
    public ResponseEntity<DeviceResponse> create(DeviceRequest request) {
        if (repository.existsDeviceBySerialNumber(request.serialNumber())) {
            throw new DeviceAlreadyExistsException("Dispositivo já está cadastrado!");
        }

        Device saved = repository.save(mapper.toEntity(request));

        URI uri = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(saved.getId())
                .toUri();

        return ResponseEntity.created(uri).body(mapper.toResponse(saved));
    }

}
