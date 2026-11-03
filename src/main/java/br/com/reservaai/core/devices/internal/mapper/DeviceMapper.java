package br.com.reservaai.core.devices.internal.mapper;

import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Transforms/Maps Entity to Response and vice versa
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Component
public class DeviceMapper {

    public List<Device> toEntities(DeviceRequest request) {
        return request.serialNumbers().stream()
                .map(serial -> toEntity(request.deviceCategory(), serial))
                .toList();
    }

    /**
     * Converts a device creation request into a device entity.
     *
     * @param category the category of the device.
     * @param serialNumber the serial number of the device.
     * @return the device entity built from the request.
     */
    public Device toEntity(DeviceCategories category, String serialNumber) {
        return Device.builder()
                .deviceCategories(category)
                .serialNumber(serialNumber)
                .build();
    }

    /**
     * Converts a device entity into a response DTO.
     *
     * @param entity the device entity to convert
     * @return the response DTO containing the device data
     */
    public DeviceResponse toResponse(Device entity) {
        return new DeviceResponse(
                entity.getId(),
                entity.getDeviceCategories(),
                entity.getSerialNumber()
        );

    }

    /**
     * Converts a page of device entities into a page of response DTOs.
     *
     * @param entities the page of device entities to convert
     * @return a page containing the mapped device response DTOs
     */
    public Page<DeviceResponse> toResponsePage(Page<Device> entities) {
        return entities.map(this::toResponse);
    }
}
