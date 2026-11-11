package br.com.reservaai.core.devices.internal.service;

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
    @DisplayName("Should count the devices of a valid category")
    void shouldCountDevicesOfAValidCategory() {

        when(repository.countByDeviceCategories(DeviceCategories.TABLET)).thenReturn(5L);

        assertEquals(5L, service.countByDeviceCategories("TABLET"));

        verify(repository).countByDeviceCategories(DeviceCategories.TABLET);
    }

    @Test
    @DisplayName("Should ignore case and surrounding spaces of the category")
    void shouldIgnoreCaseAndSpacesOfTheCategory() {

        when(repository.countByDeviceCategories(DeviceCategories.NOTEBOOK)).thenReturn(3L);

        assertEquals(3L, service.countByDeviceCategories("  notebook "));

        verify(repository).countByDeviceCategories(DeviceCategories.NOTEBOOK);
    }

    @Test
    @DisplayName("Should return zero without querying the database when the category is unknown")
    void shouldReturnZeroWhenCategoryIsUnknown() {

        assertEquals(0L, service.countByDeviceCategories("MOUSE"));

        verify(repository, never()).countByDeviceCategories(any(DeviceCategories.class));
    }

    @Test
    @DisplayName("Should return zero when there are no devices of the category")
    void shouldReturnZeroWhenThereAreNoDevices() {

        when(repository.countByDeviceCategories(DeviceCategories.HEADPHONE)).thenReturn(0L);

        assertEquals(0L, service.countByDeviceCategories("HEADPHONE"));
    }
}
