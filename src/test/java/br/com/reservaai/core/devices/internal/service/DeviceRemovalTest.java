package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.internal.dto.DeviceRequest;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import br.com.reservaai.core.devices.DeviceRemovalGuard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public class DeviceRemovalTest {

    @Mock
    private DeviceRepository repository;

    @Mock
    private DeviceMapper mapper;

    @Spy
    private List<DeviceRemovalGuard> removalGuards = new ArrayList<>();

    @InjectMocks
    private DeviceService service;

    private DeviceRequest request;

    private final DeviceCategories category = DeviceCategories.HEADPHONE;

    @Test
    @DisplayName("Should remove devices when all serial numbers exist in the specified category")
    void shouldRemoveDevicesWhenAllSerialNumbersExist() {
        // Arrange
        LinkedList<String> serialNumbers = new LinkedList<>();

        serialNumbers.add("SN001");
        serialNumbers.add("SN002");

        DeviceRequest request = new DeviceRequest(category, serialNumbers);

        Device device1 = mock(Device.class);
        Device device2 = mock(Device.class);

        when(device1.getSerialNumber()).thenReturn("SN001");
        when(device2.getSerialNumber()).thenReturn("SN002");

        when(repository.findAllBySerialNumberInAndDeviceCategories(
                serialNumbers, category
        )).thenReturn(List.of(device1, device2));

        // Act
        service.remove(request);

        // Assert
        verify(repository).findAllBySerialNumberInAndDeviceCategories(
                serialNumbers, category
        );
        verify(repository).deleteAllBySerialNumberInAndDeviceCategories(
                serialNumbers, category
        );
    }

    @Test
    @DisplayName("Should throw NotFoundException when some serial numbers do not exist")
    void shouldThrowExceptionWhenSomeSerialNumbersAreMissing() {
        // Arrange
        LinkedList<String> serialNumbers = new LinkedList<>();

        serialNumbers.add("SN001");
        serialNumbers.add("SN002");

        DeviceRequest request = new DeviceRequest(category, serialNumbers);

        Device device = mock(Device.class);
        when(device.getSerialNumber()).thenReturn("SN001");

        when(repository.findAllBySerialNumberInAndDeviceCategories(
                serialNumbers, category
        )).thenReturn(List.of(device));

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> service.remove(request)
        );

        assertTrue(exception.getMessage().contains("SN002"));

        verify(repository, never())
                .deleteAllBySerialNumberInAndDeviceCategories(
                        anyCollection(), any(DeviceCategories.class)
                );
    }

    @Test
    @DisplayName("Should throw NotFoundException when no serial numbers exist")
    void shouldThrowExceptionWhenNoSerialNumbersAreFound() {
        // Arrange
        LinkedList<String> serialNumbers = new LinkedList<>();

        serialNumbers.add("SN999");
        serialNumbers.add("SN998");

        DeviceRequest request = new DeviceRequest(category, serialNumbers);

        when(repository.findAllBySerialNumberInAndDeviceCategories(
                serialNumbers, category
        )).thenReturn(List.of());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> service.remove(request)
        );

        assertTrue(exception.getMessage().contains("SN999"));
        assertTrue(exception.getMessage().contains("SN998"));

        verify(repository, never())
                .deleteAllBySerialNumberInAndDeviceCategories(
                        anyCollection(), any(DeviceCategories.class)
                );
    }


}
