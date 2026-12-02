package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Reservation} persistence operations.
 * <p>
 * Provides the standard CRUD operations for reservations, identified by {@link UUID}.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    /**
     * Ids of the rooms that already have a blocking reservation overlapping the given period.
     *
     * @param statuses the reservation statuses to consider.
     * @param startAt the start date and time of the period.
     * @param endAt the end date and time of the period.
     * @return the IDs of the rooms that are reserved in the period.
     */
    @Query("""
            select distinct r.roomId from Reservation r
            where r.roomId is not null
              and r.status in :statuses
              and r.startAt < :endAt
              and r.endAt > :startAt
            """)
    List<UUID> findBusyRoomIds(
            @Param("statuses") Collection<ReservationStatus> statuses,
            @Param("startAt") ZonedDateTime startAt,
            @Param("endAt") ZonedDateTime endAt
    );

    /**
     * Whether the room already has a blocking reservation overlapping the given period.
     *
     * @param roomId the ID of the room.
     * @param statuses the reservation statuses to consider.
     * @param startAt the start date and time of the period.
     * @param endAt the end date and time of the period.
     * @return true if the room already has a reservation in the period.
     */
    @Query("""
            select count(r) > 0 from Reservation r
            where r.roomId = :roomId
              and r.status in :statuses
              and r.startAt < :endAt
              and r.endAt > :startAt
            """)
    boolean existsRoomConflict(
            @Param("roomId") UUID roomId,
            @Param("statuses") Collection<ReservationStatus> statuses,
            @Param("startAt") ZonedDateTime startAt,
            @Param("endAt") ZonedDateTime endAt
    );

    /**
     * Total quantity of the device category already held by blocking reservations
     * overlapping the given period.
     *
     * @param category the category of the device.
     * @param statuses the reservation statuses to consider.
     * @param startAt the start date and time of the period.
     * @param endAt the end date and time of the period.
     * @return the total number of devices reserved in the period.
     */
    @Query("""
            select coalesce(sum(r.quantity), 0) from Reservation r
            where r.deviceCategory = :category
              and r.status in :statuses
              and r.startAt < :endAt
              and r.endAt > :startAt
            """)
    long sumReservedQuantity(
            @Param("category") String category,
            @Param("statuses") Collection<ReservationStatus> statuses,
            @Param("startAt") ZonedDateTime startAt,
            @Param("endAt") ZonedDateTime endAt
    );

    /**
     * Finds all reservations made by a user, ordered from the newest to the oldest start date.
     *
     * @param requesterId the ID of the user who made the reservations
     * @param pageable    the pagination information
     * @return the page of the user's reservations
     */
    Page<Reservation> findByRequesterIdOrderByStartAtDesc(UUID requesterId, Pageable pageable);

    /**
     * Retrieves reservations (rooms and devices) with the specified status whose start date
     * falls within the given date and time range.
     *
     * @param status the reservation status used to filter the results
     * @param from the inclusive start of the date and time range
     * @param to the exclusive end of the date and time range
     * @param pageable the pagination information
     * @return a page of reservations matching the specified criteria
     */
    @Query("""
        select r from Reservation r
        where r.status = :status
          and r.startAt >= :from
          and r.startAt < :to
        """)
    Page<Reservation> findReservationsByStatusBetween(
            @Param("status") ReservationStatus status,
            @Param("from") ZonedDateTime from,
            @Param("to") ZonedDateTime to,
            Pageable pageable
    );

    /**
     * Finds the room reservations made by the given requesters.
     * <p>
     * Device reservations are excluded: only rows with a {@code roomId} are returned.
     * Meant to be called with the ids of the users that have the SENAI profile
     * (resolved through {@code UserApi}), so the result contains only the room
     * reservations requested by SENAI users.
     * </p>
     *
     * @param status the reservation status used to filter the results
     * @param requesterIds Ids of the users whose room reservations should be returned.
     * @return Room reservations whose requester is one of the given users, newest first.
     */
    List<Reservation> findByRoomIdIsNotNullAndStatusAndRequesterIdInOrderByStartAtDesc(
            ReservationStatus status, Collection<UUID> requesterIds);

    /**
     * Finds all room reservations with the given status, ordered by start date.
     * <p>
     * Device reservations are excluded: only rows with a {@code roomId} are returned.
     * </p>
     *
     * @param status the reservation status used to filter the results
     * @return the room reservations with the status, from the earliest to the latest start
     */
    List<Reservation> findByRoomIdIsNotNullAndStatusOrderByStartAt(ReservationStatus status);

    /**
     * Whether the room has a reservation with one of the given statuses that has not ended yet.
     *
     * @param roomId   the ID of the room
     * @param statuses the reservation statuses to consider
     * @param now      the instant used to tell which reservations have not ended yet
     * @return true if the room still has an active reservation
     */
    boolean existsByRoomIdAndStatusInAndEndAtAfter(UUID roomId, Collection<ReservationStatus> statuses, ZonedDateTime now);

    /**
     * Finds the reservations of a device category with one of the given statuses that have not ended yet.
     *
     * @param deviceCategory the device category
     * @param statuses       the reservation statuses to consider
     * @param now            the instant used to tell which reservations have not ended yet
     * @return the active reservations of the category
     */
    List<Reservation> findByDeviceCategoryAndStatusInAndEndAtAfter(
            String deviceCategory, Collection<ReservationStatus> statuses, ZonedDateTime now);

    /**
     * Deletes every reservation made by a user.
     *
     * @param requesterId the ID of the user
     */
    @Modifying
    @Query("delete from Reservation r where r.requesterId = :requesterId")
    void deleteByRequester(@Param("requesterId") UUID requesterId);

    /**
     * Copies the room name to every reservation of the room, keeping the name after the room is removed.
     *
     * @param roomId   the ID of the room
     * @param roomName the location (name) of the room
     */
    @Modifying
    @Query("update Reservation r set r.roomName = :roomName where r.roomId = :roomId")
    void snapshotRoomName(@Param("roomId") UUID roomId, @Param("roomName") String roomName);
}
