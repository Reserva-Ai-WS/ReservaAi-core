package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.devices.DeviceRemovalGuard;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomRemovalGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Prevents the removal of rooms and devices that still have active reservations (RN-48).
 * An active reservation is one that is pending or approved and has not ended yet.
 *
 * @since v1.0
 */
@Component
@RequiredArgsConstructor
class ReservationRemovalGuard implements RoomRemovalGuard, DeviceRemovalGuard {

    private final ReservationRepository repository;

    /**
     * {@inheritDoc}
     *
     * @throws ResponseStatusException HTTP 400 if the room has active reservations
     */
    @Override
    @Transactional(readOnly = true)
    public void ensureRoomCanBeRemoved(UUID roomId) {
        boolean active = repository.existsByRoomIdAndStatusInAndEndAtAfter(
                roomId, ReservationStatus.BLOCKING, ZonedDateTime.now());

        if (active) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Não é possível remover uma sala com reservas ativas.");
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws ResponseStatusException HTTP 400 if the remaining stock cannot cover the active reservations
     */
    @Override
    @Transactional(readOnly = true)
    public void ensureStockCanBeReduced(DeviceCategories category, long remainingStock) {
        List<Reservation> active = repository.findByDeviceCategoryAndStatusInAndEndAtAfter(
                category.name(), ReservationStatus.BLOCKING, ZonedDateTime.now());

        if (peakQuantity(active) > remainingStock) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Não é possível remover: existem reservas ativas que dependem desses dispositivos.");
        }
    }

    /**
     * Finds the largest quantity held at the same time by the given reservations.
     *
     * @param reservations the active reservations of one device category
     * @return the peak quantity reserved at any instant
     */
    private long peakQuantity(List<Reservation> reservations) {
        long peak = 0;
        for (Reservation reference : reservations) {
            ZonedDateTime instant = reference.getStartAt();
            long held = reservations.stream()
                    .filter(other -> !other.getStartAt().isAfter(instant) && other.getEndAt().isAfter(instant))
                    .mapToLong(Reservation::getQuantity)
                    .sum();
            peak = Math.max(peak, held);
        }
        return peak;
    }
}
