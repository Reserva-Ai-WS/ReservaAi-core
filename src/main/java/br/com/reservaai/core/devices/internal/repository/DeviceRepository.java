package br.com.reservaai.core.devices.internal.repository;

import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.enums.DeviceCategories;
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

    boolean existsDeviceBySerialNumber(String serialNumber);

    @Query("""
        SELECT d.serialNumber from Device d
        WHERE d.serialNumber IN :serials
    """)
    Set<String> findExistingSerialNumbers(@Param("serials") LinkedList<String> serialNumbers);

    List<Device> findAllBySerialNumberInAndDeviceCategories(Collection<String> serialNumbers, DeviceCategories deviceCategory);

    void deleteAllBySerialNumberInAndDeviceCategories(Collection<String> serialNumbers, DeviceCategories deviceCategory);

    long countByDeviceCategoriesContainsIgnoreCase(String deviceCategories);
}
