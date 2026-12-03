package br.com.reservaai.core.devices.internal.mapper;

import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link DeviceMapper}: the response tells whether each device is available.
 */
class DeviceMapperTest {

    private final DeviceMapper mapper = new DeviceMapper();

    @Test
    @DisplayName("Response is available for a new device (default status)")
    void newDeviceIsAvailable() {
        Device device = mapper.toEntity(DeviceCategories.NOTEBOOK, "10001");

        assertTrue(mapper.toResponse(device).available());
    }

    @Test
    @DisplayName("Response is not available for a device marked as unavailable")
    void unavailableDevice() {
        Device device = mapper.toEntity(DeviceCategories.NOTEBOOK, "10002");
        device.setDeviceAvailability(DeviceAvailability.UNAVAILABLE);

        DeviceResponse response = mapper.toResponse(device);

        assertFalse(response.available());
    }
}
