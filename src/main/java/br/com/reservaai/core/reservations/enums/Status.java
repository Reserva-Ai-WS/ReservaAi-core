package br.com.reservaai.core.reservations.enums;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

/**
 * Represents the lifecycle states of a reservation in the system.
 *
 * <ul>
 *   <li>PENDING - Reservation created and awaiting approval.</li>
 *   <li>APPROVED - Reservation approved by a manager or administrator.</li>
 *   <li>REJECTED - Reservation rejected during the approval flow.</li>
 *   <li>CANCELED - Reservation canceled before it took place.</li>
 *   <li>COMPLETED - Reservation whose scheduled period has finished.</li>
 * </ul>
 */
@Schema(description = "Available reservation statuses in the system")
public enum Status {

    @Schema(description = "Reservation created and awaiting approval")
    PENDING,

    @Schema(description = "Reservation approved by a manager or administrator")
    APPROVED,

    @Schema(description = "Reservation rejected during the approval flow")
    REJECTED,

    @Schema(description = "Reservation canceled before it took place")
    CANCELED,

    @Schema(description = "Reservation whose scheduled period has finished")
    COMPLETED;

    /**
     * Statuses that keep a reservation active and therefore block the requested
     * room or devices for the reserved period.
     */
    public static final Set<Status> BLOCKING = Set.of(PENDING, APPROVED);
}
