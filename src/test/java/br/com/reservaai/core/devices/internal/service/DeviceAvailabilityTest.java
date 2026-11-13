package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.dto.DeviceResponse;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the {@code changeAvailability} method of {@link DeviceService}.
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class DeviceAvailabilityTest {

    @Mock
    private DeviceRepository repository;

    @Mock
    private DeviceMapper mapper;

    @Mock
    private UserApi userApi;

    @InjectMocks
    private DeviceService service;

    private static final String USERNAME = "user@reservaai.com";

    private LinkedList<String> serialNumbers;
    private DeviceRequest request;

    @BeforeEach
    void setUp() {
        serialNumbers = new LinkedList<>(List.of("SN001"));

        request = new DeviceRequest(
                DeviceCategories.TABLET,
                serialNumbers
        );
    }

    private Device device(DeviceCategories category, DeviceAvailability availability) {
        return Device.builder()
                .deviceCategories(category)
                .serialNumber("SN001")
                .deviceAvailability(availability)
                .build();
    }

    @Test
    @DisplayName("Should throw ForbiddenException when the role is not allowed")
    void shouldThrowForbiddenWhenRoleIsNotAllowed() {
        // Arrange
        when(userApi.findByRole(USERNAME)).thenReturn("STUDENT");

        // Act
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> service.changeAvailability(USERNAME, request)
        );

        // Assert
        assertEquals(
                "Seu perfil não pode alterar a disponibilidade do dispositivo",
                exception.getMessage()
        );

        verify(userApi).findByRole(USERNAME);
        verify(repository, never()).findAllBySerialNumberIn(anyCollection());
        verify(repository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Should toggle a TABLET from AVAILABLE to UNAVAILABLE for MANAGEMENT")
    void shouldToggleTabletToUnavailableForManagement() {
        // Arrange
        Device tablet = device(DeviceCategories.TABLET, DeviceAvailability.AVAILABLE);
        List<Device> devices = List.of(tablet);

        DeviceResponse response = mock(DeviceResponse.class);
        List<DeviceResponse> responses = List.of(response);

        when(userApi.findByRole(USERNAME)).thenReturn("MANAGEMENT");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(devices);
        when(repository.saveAll(devices)).thenReturn(devices);
        when(mapper.toResponseList(devices)).thenReturn(responses);

        // Act
        List<DeviceResponse> result = service.changeAvailability(USERNAME, request);

        // Assert
        assertEquals(DeviceAvailability.UNAVAILABLE, tablet.getDeviceAvailability());
        assertSame(responses, result);

        verify(repository).findAllBySerialNumberIn(serialNumbers);
        verify(repository).saveAll(devices);
        verify(mapper).toResponseList(devices);
    }

    @Test
    @DisplayName("Should toggle a TABLET from UNAVAILABLE to AVAILABLE for MANAGEMENT")
    void shouldToggleTabletToAvailableForManagement() {
        // Arrange
        Device tablet = device(DeviceCategories.TABLET, DeviceAvailability.UNAVAILABLE);
        List<Device> devices = List.of(tablet);

        when(userApi.findByRole(USERNAME)).thenReturn("MANAGEMENT");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(devices);
        when(repository.saveAll(devices)).thenReturn(devices);
        when(mapper.toResponseList(devices)).thenReturn(List.of());

        // Act
        service.changeAvailability(USERNAME, request);

        // Assert
        assertEquals(DeviceAvailability.AVAILABLE, tablet.getDeviceAvailability());
    }

    @Test
    @DisplayName("Should throw ForbiddenException when MANAGEMENT changes a NOTEBOOK")
    void shouldThrowForbiddenWhenManagementChangesNotebook() {
        // Arrange
        Device notebook = device(DeviceCategories.NOTEBOOK, DeviceAvailability.AVAILABLE);

        when(userApi.findByRole(USERNAME)).thenReturn("MANAGEMENT");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(List.of(notebook));

        // Act
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> service.changeAvailability(USERNAME, request)
        );

        // Assert
        assertEquals(
                "Seu perfil não pode alterar a disponibilidade desse dispositivo",
                exception.getMessage()
        );

        assertEquals(DeviceAvailability.AVAILABLE, notebook.getDeviceAvailability());
        verify(repository, never()).saveAll(anyList());
        verify(mapper, never()).toResponseList(anyList());
    }

    @Test
    @DisplayName("Should throw ForbiddenException when MANAGEMENT changes a HEADPHONE")
    void shouldThrowForbiddenWhenManagementChangesHeadphone() {
        // Arrange
        Device headphone = device(DeviceCategories.HEADPHONE, DeviceAvailability.AVAILABLE);

        when(userApi.findByRole(USERNAME)).thenReturn("MANAGEMENT");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(List.of(headphone));

        // Act
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> service.changeAvailability(USERNAME, request)
        );

        // Assert
        assertEquals(
                "Seu perfil não pode alterar a disponibilidade desse dispositivo",
                exception.getMessage()
        );

        assertEquals(DeviceAvailability.AVAILABLE, headphone.getDeviceAvailability());
        verify(repository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Should allow WEG to change a NOTEBOOK availability")
    void shouldAllowWegToChangeNotebook() {
        // Arrange
        Device notebook = device(DeviceCategories.NOTEBOOK, DeviceAvailability.AVAILABLE);
        List<Device> devices = List.of(notebook);

        when(userApi.findByRole(USERNAME)).thenReturn("WEG");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(devices);
        when(repository.saveAll(devices)).thenReturn(devices);
        when(mapper.toResponseList(devices)).thenReturn(List.of());

        // Act
        service.changeAvailability(USERNAME, request);

        // Assert
        assertEquals(DeviceAvailability.UNAVAILABLE, notebook.getDeviceAvailability());
        verify(repository).saveAll(devices);
    }

    @Test
    @DisplayName("Should allow WEG to change a HEADPHONE availability")
    void shouldAllowWegToChangeHeadphone() {
        // Arrange
        Device headphone = device(DeviceCategories.HEADPHONE, DeviceAvailability.AVAILABLE);
        List<Device> devices = List.of(headphone);

        when(userApi.findByRole(USERNAME)).thenReturn("WEG");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(devices);
        when(repository.saveAll(devices)).thenReturn(devices);
        when(mapper.toResponseList(devices)).thenReturn(List.of());

        // Act
        service.changeAvailability(USERNAME, request);

        // Assert
        assertEquals(DeviceAvailability.UNAVAILABLE, headphone.getDeviceAvailability());
        verify(repository).saveAll(devices);
    }

    @Test
    @DisplayName("Should throw ForbiddenException when WEG changes a TABLET")
    void shouldThrowForbiddenWhenWegChangesTablet() {
        // Arrange
        Device tablet = device(DeviceCategories.TABLET, DeviceAvailability.AVAILABLE);

        when(userApi.findByRole(USERNAME)).thenReturn("WEG");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(List.of(tablet));

        // Act
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> service.changeAvailability(USERNAME, request)
        );

        // Assert
        assertEquals(
                "Seu perfil não pode alterar a disponibilidade desse dispositivo",
                exception.getMessage()
        );

        assertEquals(DeviceAvailability.AVAILABLE, tablet.getDeviceAvailability());
        verify(repository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Should return an empty list when no device matches the serial numbers")
    void shouldReturnEmptyListWhenNoDeviceMatches() {
        // Arrange
        when(userApi.findByRole(USERNAME)).thenReturn("MANAGEMENT");
        when(repository.findAllBySerialNumberIn(serialNumbers)).thenReturn(List.of());
        when(repository.saveAll(List.of())).thenReturn(List.of());
        when(mapper.toResponseList(List.of())).thenReturn(List.of());

        // Act
        List<DeviceResponse> result = service.changeAvailability(USERNAME, request);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).saveAll(List.of());
    }
}
