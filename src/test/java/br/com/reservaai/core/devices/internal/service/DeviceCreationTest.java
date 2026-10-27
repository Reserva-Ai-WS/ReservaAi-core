package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.exceptions.DeviceAlreadyExistsException;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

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

    private DeviceRequest request;

    @BeforeEach
    void setUp() {
        LinkedList<String> serialNumbers = new LinkedList<>(
                List.of("SN001", "SN002")
        );

        request = new DeviceRequest(
                DeviceCategories.HEADPHONE,
                serialNumbers
        );

        MockHttpServletRequest httpRequest =
                new MockHttpServletRequest("POST", "/devices");

        httpRequest.setScheme("http");
        httpRequest.setServerName("localhost");
        httpRequest.setServerPort(8080);

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(httpRequest)
        );
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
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
        ResponseEntity<List<DeviceResponse>> result =
                service.create(request);

        // Assert
        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertNotNull(result.getHeaders().getLocation());
        assertEquals(
                "http://localhost:8080/devices",
                result.getHeaders().getLocation().toString()
        );

        assertNotNull(result.getBody());
        assertEquals(2, result.getBody().size());
        assertSame(response1, result.getBody().get(0));
        assertSame(response2, result.getBody().get(1));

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
