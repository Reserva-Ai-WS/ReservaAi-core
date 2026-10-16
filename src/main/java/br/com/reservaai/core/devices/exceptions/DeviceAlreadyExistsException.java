package br.com.reservaai.core.devices.exceptions;

/**
 * Exception used when there is a serial number conflict.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public class DeviceAlreadyExistsException extends RuntimeException {
    public DeviceAlreadyExistsException(String message) {
        super(message);
    }
}
