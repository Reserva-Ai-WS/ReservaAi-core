package br.com.reservaai.core.devices.internal.exceptions;

import br.com.reservaai.core.shared.exceptions.ConflictException;

/**
 * Exception used when there is a serial number conflict.
 *
 * @since v1.0
 * @author Enzo Venturi
 */
public class DeviceAlreadyExistsException extends ConflictException {
    public DeviceAlreadyExistsException(String message) {
        super(message);
    }
}
