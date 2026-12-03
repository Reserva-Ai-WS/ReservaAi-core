package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the {@code listAll} method of {@link DeviceService}.
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class DeviceListingTest {

    @Mock
    private DeviceRepository repository;

    @Mock
    private DeviceMapper mapper;

    @InjectMocks
    private DeviceService service;

    @Test
    @DisplayName("Should return all devices mapped to responses")
    void shouldReturnAllDevicesMappedToResponses() {
        // Arrange
        Device device1 = mock(Device.class);
        Device device2 = mock(Device.class);

        DeviceResponse response1 = mock(DeviceResponse.class);
        DeviceResponse response2 = mock(DeviceResponse.class);

        List<Device> devices = List.of(device1, device2);
        List<DeviceResponse> responses = List.of(response1, response2);

        when(repository.findAll()).thenReturn(devices);
        when(mapper.toResponseList(devices)).thenReturn(responses);

        // Act
        List<DeviceResponse> result = service.listAll();

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(response1, result.get(0));
        assertSame(response2, result.get(1));

        verify(repository).findAll();
        verify(mapper).toResponseList(devices);
    }

    @Test
    @DisplayName("Should return an empty list when there are no devices")
    void shouldReturnEmptyListWhenThereAreNoDevices() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of());
        when(mapper.toResponseList(List.of())).thenReturn(List.of());

        // Act
        List<DeviceResponse> result = service.listAll();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).findAll();
        verify(mapper).toResponseList(List.of());
    }
}
