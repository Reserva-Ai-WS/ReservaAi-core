package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.internal.dto.DeviceCreationRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.exceptions.DeviceAlreadyExistsException;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class DeviceCreationTest {

    @Mock
    private DeviceRepository repository;

    @Mock
    private DeviceMapper mapper;

    @InjectMocks
    private DeviceService service;

    private DeviceCreationRequest request;

    @BeforeEach
    void setUp() {
        LinkedList<String> serialNumbers = new LinkedList<>(
                List.of("SN001", "SN002")
        );

        request = new DeviceCreationRequest(
                DeviceCategories.HEADPHONE,
                serialNumbers
        );
    }

    @Test
    void shouldCreateDevicesWhenSerialNumbersDoNotExist() {
        // Arrange
        Device device1 = mock(Device.class);
        Device device2 = mock(Device.class);

        DeviceResponse response1 = mock(DeviceResponse.class);
        DeviceResponse response2 = mock(DeviceResponse.class);

        List<Device> devices = List.of(device1, device2);

        when(repository.findExistingSerialNumbers(
                request.serialNumbers()
        )).thenReturn(Set.of());

        when(mapper.toEntities(request)).thenReturn(devices);
        when(repository.saveAll(devices)).thenReturn(devices);

        when(mapper.toResponse(device1)).thenReturn(response1);
        when(mapper.toResponse(device2)).thenReturn(response2);

        // Act
        List<DeviceResponse> result = service.create(request);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        assertSame(response1, result.get(0));
        assertSame(response2, result.get(1));

        verify(repository).findExistingSerialNumbers(
                request.serialNumbers()
        );
        verify(mapper).toEntities(request);
        verify(repository).saveAll(devices);
        verify(mapper).toResponse(device1);
        verify(mapper).toResponse(device2);
    }

    @Test
    void shouldThrowExceptionWhenOneSerialNumberAlreadyExists() {
        // Arrange
        Set<String> existingSerialNumbers = Set.of("SN001");

        when(repository.findExistingSerialNumbers(
                request.serialNumbers()
        )).thenReturn(existingSerialNumbers);

        // Act
        DeviceAlreadyExistsException exception =
                assertThrows(
                        DeviceAlreadyExistsException.class,
                        () -> service.create(request)
                );

        // Assert
        assertEquals(
                "Dispositivo com código de série: " + existingSerialNumbers
                        + " já foi cadastrado!",
                exception.getMessage()
        );

        verify(repository).findExistingSerialNumbers(
                request.serialNumbers()
        );

        verify(repository, never()).saveAll(anyList());
        verify(mapper, never()).toEntities(any());
    }

    @Test
    void shouldThrowExceptionWhenMultipleSerialNumbersAlreadyExist() {
        // Arrange
        Set<String> existingSerialNumbers =
                Set.of("SN001", "SN002");

        when(repository.findExistingSerialNumbers(
                request.serialNumbers()
        )).thenReturn(existingSerialNumbers);

        // Act
        DeviceAlreadyExistsException exception =
                assertThrows(
                        DeviceAlreadyExistsException.class,
                        () -> service.create(request)
                );

        // Assert
        assertTrue(
                exception.getMessage().startsWith(
                        "Dispositivos "
                )
        );

        assertTrue(
                exception.getMessage().endsWith(
                        " já estão cadastrados!"
                )
        );

        for (String serialNumber : existingSerialNumbers) {
            assertTrue(exception.getMessage().contains(serialNumber));
        }

        verify(repository).findExistingSerialNumbers(
                request.serialNumbers()
        );

        verify(repository, never()).saveAll(anyList());
        verify(mapper, never()).toEntities(any());
    }
}
