package br.com.reservaai.core.devices.repository;

import br.com.reservaai.core.devices.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * JPA Repository interface
 *
 * @since v1.0
 * @author Enzo Venturi
 */
@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {
    boolean existsDeviceBySerialNumber(String serialNumber);
}
