package br.com.reservaai.core.devices;

import br.com.reservaai.core.devices.enums.DeviceCategories;

import java.util.UUID;

public record DeviceSummary(UUID id, DeviceCategories deviceCategory, String serialNumber) {
}
