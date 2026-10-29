package br.com.reservaai.core.devices;

import br.com.reservaai.core.devices.enums.DeviceCategories;

import java.util.UUID;

/**
 * Public API of the devices module.
 * It is the only entry point other modules may use to access device data.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public interface DeviceApi {

    /**
     * Checks if a device exists.
     *
     * @param id the device's ID
     * @return {@code true} if the device exists
     */
    boolean exists(UUID id);

    long countByDeviceCategories(String deviceCategories);
}
