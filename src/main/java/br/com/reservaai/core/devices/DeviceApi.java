package br.com.reservaai.core.devices;

import java.util.Optional;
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
     * Finds a device by its serial number.
     *
     * @param serialNumber the device's serial number
     * @return the device summary, or empty if it does not exist
     */
    Optional<DeviceSummary> findBySerialNumber(String serialNumber);

    /**
     * Checks if a device exists.
     *
     * @param id the device's ID
     * @return {@code true} if the device exists
     */
    boolean exists(UUID id);
}
