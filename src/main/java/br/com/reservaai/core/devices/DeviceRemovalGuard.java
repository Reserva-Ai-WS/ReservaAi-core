package br.com.reservaai.core.devices;

import br.com.reservaai.core.devices.enums.DeviceCategories;

/**
 * Extension point that lets other modules veto the removal of devices.
 * <p>
 * Every implementation is consulted before devices are removed and must throw an exception
 * when the removal would break something it owns (for example, active reservations).
 * </p>
 *
 * @since v1.0
 */
public interface DeviceRemovalGuard {

    /**
     * Checks whether the stock of a category can be reduced.
     *
     * @param category       the category of the devices being removed
     * @param remainingStock how many devices of the category would remain after the removal
     */
    void ensureStockCanBeReduced(DeviceCategories category, long remainingStock);
}
