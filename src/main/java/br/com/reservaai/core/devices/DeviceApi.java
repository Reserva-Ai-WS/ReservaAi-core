package br.com.reservaai.core.devices;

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

    /**
     * Counts the devices of a category that can be reserved (the ones marked as available).
     *
     * @param deviceCategories the device category name, case-insensitive
     * @return the number of available devices in the category, or {@code 0} if the category is unknown
     */
    long countByDeviceCategories(String deviceCategories);

    /**
     * Checks whether the text is the name of a registered device category.
     *
     * @param category the category name, case-insensitive and ignoring surrounding spaces
     * @return {@code true} if the category exists
     */
    boolean isValidCategory(String category);
}
