package br.com.reservaai.core.identity.internal.user.enums;

/**
 * Represents user access profiles and permission levels in the system.
 *
 * <ul>
 *   <li>WEG - User associated with the WEG organization.</li>
 *   <li>SENAI - User associated with SENAI.</li>
 *   <li>ADMIN - Administrator with full access to system features.</li>
 *   <li>MANAGEMENT - Manager with permissions related to reservation and resource management.</li>
 * </ul>
 */
public enum Role {
    WEG,
    SENAI,
    ADMIN,
    MANAGEMENT
}
