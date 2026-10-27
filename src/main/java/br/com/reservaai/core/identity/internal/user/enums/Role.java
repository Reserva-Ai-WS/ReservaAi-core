package br.com.reservaai.core.identity.internal.user.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents user access profiles and permission levels in the system.
 *
 * <ul>
 *   <li>WEG - User associated with the WEG organization.</li>
 *   <li>SENAI - User associated with SENAI.</li>
 *   <li>ADMIN - Administrator with full access to system features.</li>
 *   <li>MANAGEMENT - Manager responsible for reservation and resource management.</li>
 * </ul>
 */
@Schema(description = "Available user roles and access profiles in the system")
public enum Role {

    @Schema(description = "User associated with the WEG organization")
    WEG,

    @Schema(description = "User associated with SENAI")
    SENAI,

    @Schema(description = "Administrator with full access to system features")
    ADMIN,

    @Schema(description = "Manager responsible for reservation and resource management")
    MANAGEMENT
}