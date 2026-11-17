package br.com.reservaai.core.devices.internal.repository;

import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import org.apache.tomcat.util.http.fileupload.util.LimitedInputStream;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.*;

/**
 * JPA Repository interface
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {

    /**
     * Checks whether a device with the given serial number is already registered.
     *
     * @param serialNumber the serial number to look for
     * @return {@code true} if a device with this serial number exists
     */
    boolean existsDeviceBySerialNumber(String serialNumber);

    /**
     * Finds which of the given serial numbers are already registered.
     *
     * @param serialNumbers the serial numbers to check
     * @return the serial numbers that already exist
     */
    @Query("""
        SELECT d.serialNumber from Device d
        WHERE d.serialNumber IN :serials
    """)
    Set<String> findExistingSerialNumbers(@Param("serials") LinkedList<String> serialNumbers);


    /**
     * Finds the devices whose serial number is in the given collection.
     *
     * @param serialNumbers the serial numbers to look for
     * @return the matching devices
     */
    List<Device> findAllBySerialNumberIn(Collection<String> serialNumbers);

    /**
     * Finds the devices of a category whose serial number is in the given collection.
     *
     * @param serialNumbers the serial numbers to look for
     * @param deviceCategory the category the devices must belong to
     * @return the matching devices
     */
    List<Device> findAllBySerialNumberInAndDeviceCategories(Collection<String> serialNumbers, DeviceCategories deviceCategory);

    /**
     * Deletes the devices of a category whose serial number is in the given collection.
     *
     * @param serialNumbers the serial numbers of the devices to delete
     * @param deviceCategory the category the devices must belong to
     */
    void deleteAllBySerialNumberInAndDeviceCategories(Collection<String> serialNumbers, DeviceCategories deviceCategory);

    /**
     * Counts the devices of a category.
     *
     * @param deviceCategories the device category
     * @return the number of devices in the category
     */
    long countByDeviceCategories(DeviceCategories deviceCategories);

    /**
     * Counts the devices of a category that are in the given availability state.
     *
     * @param deviceCategories   the device category
     * @param deviceAvailability the availability state
     * @return the number of matching devices
     */
    long countByDeviceCategoriesAndDeviceAvailability(DeviceCategories deviceCategories,
                                                      br.com.reservaai.core.devices.enums.DeviceAvailability deviceAvailability);
}
