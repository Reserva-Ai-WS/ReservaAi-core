package br.com.reservaai.core.devices;

import java.util.Optional;
import java.util.UUID;

public interface DeviceApi {
    Optional<DeviceSummary> findBySerialNumber(String serialNumber);
    boolean exists(UUID id);
}
