/**
 * Devices module.
 * Manages the registration and removal of loanable devices
 * (notebooks, tablets and headphones).
 * Other modules must access it only through {@link br.com.reservaai.core.devices.DeviceApi}.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Devices",
        allowedDependencies = { "identity", "shared" }
)
package br.com.reservaai.core.devices;