package br.com.reservaai.core.devices.internal.service;

import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.mapper.DeviceMapper;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the query methods of {@link DeviceService}
 * ({@code exists} and {@code countByDeviceCategories}).
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class DeviceQueryTest {

    @Mock
    private DeviceRepository repository;

    @Mock
    private DeviceMapper mapper;

    @InjectMocks
    private DeviceService service;

    @Test
    @DisplayName("Should return true when the device exists")
    void shouldReturnTrueWhenDeviceExists() {

        UUID id = UUID.randomUUID();

        when(repository.existsById(id)).thenReturn(true);

        assertTrue(service.exists(id));

        verify(repository).existsById(id);
    }

    @Test
    @DisplayName("Should return false when the device does not exist")
    void shouldReturnFalseWhenDeviceDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(repository.existsById(id)).thenReturn(false);

        assertFalse(service.exists(id));

        verify(repository).existsById(id);
    }

    @Test
    @DisplayName("Should count only the available devices of a valid category")
    void shouldCountDevicesOfAValidCategory() {

        when(repository.countByDeviceCategoriesAndDeviceAvailability(DeviceCategories.TABLET, DeviceAvailability.AVAILABLE)).thenReturn(5L);

        assertEquals(5L, service.countByDeviceCategories("TABLET"));

        verify(repository).countByDeviceCategoriesAndDeviceAvailability(DeviceCategories.TABLET, DeviceAvailability.AVAILABLE);
    }

    @Test
    @DisplayName("Should ignore case and surrounding spaces of the category")
    void shouldIgnoreCaseAndSpacesOfTheCategory() {

        when(repository.countByDeviceCategoriesAndDeviceAvailability(DeviceCategories.NOTEBOOK, DeviceAvailability.AVAILABLE)).thenReturn(3L);

        assertEquals(3L, service.countByDeviceCategories("  notebook "));

        verify(repository).countByDeviceCategoriesAndDeviceAvailability(DeviceCategories.NOTEBOOK, DeviceAvailability.AVAILABLE);
    }

    @Test
    @DisplayName("Should return zero without querying the database when the category is unknown")
    void shouldReturnZeroWhenCategoryIsUnknown() {

        assertEquals(0L, service.countByDeviceCategories("MOUSE"));

        verify(repository, never()).countByDeviceCategoriesAndDeviceAvailability(any(DeviceCategories.class), any(DeviceAvailability.class));
    }

    @Test
    @DisplayName("Should return zero when there are no devices of the category")
    void shouldReturnZeroWhenThereAreNoDevices() {

        when(repository.countByDeviceCategoriesAndDeviceAvailability(DeviceCategories.HEADPHONE, DeviceAvailability.AVAILABLE)).thenReturn(0L);

        assertEquals(0L, service.countByDeviceCategories("HEADPHONE"));
    }
}
