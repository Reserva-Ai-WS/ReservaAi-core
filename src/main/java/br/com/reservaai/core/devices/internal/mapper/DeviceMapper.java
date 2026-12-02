package br.com.reservaai.core.devices.internal.mapper;

import br.com.reservaai.core.devices.internal.dto.DeviceCreationRequest;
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

    /**
     * Converts a device registration request into one device entity per serial number.
     *
     * @param request the request with the device category and the serial numbers
     * @return the list of device entities built from the request
     */
    public List<Device> toEntities(DeviceCreationRequest request) {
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
                entity.getSerialNumber(),
                entity.getDeviceAvailability() == br.com.reservaai.core.devices.enums.DeviceAvailability.AVAILABLE
        );

    }

    /**
     * Converts a list of device entities into a list of response DTOs.
     *
     * @param devices the device entities to convert
     * @return the list of response DTOs containing the device data
     */
    public List<DeviceResponse> toResponseList(List<Device> devices)
    {
        return devices.stream()
                .map(this::toResponse)
                .toList();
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
