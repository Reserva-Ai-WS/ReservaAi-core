package br.com.reservaai.core.reservations.enums;

/**
 * Kind of resource a reservation refers to.
 * Tablets and notebooks are both {@link #DEVICE}, so they share
 * the same endpoints and business rules.
 *
 * @since v1.0
 * @author gabriel_behling
 */
public enum ReservationType {

    /** Reservation of a room. */
    ROOM,

    /** Reservation of a device (tablet or notebook). */
    DEVICE

}
