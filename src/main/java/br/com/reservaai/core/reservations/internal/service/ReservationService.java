package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.reservations.ReservationPreApprovedEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import br.com.reservaai.core.devices.DeviceApi;
import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.reservations.ReservationApprovedEvent;
import br.com.reservaai.core.reservations.ReservationCancelledEvent;
import br.com.reservaai.core.reservations.ReservationRejectedEvent;
import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.dto.*;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import br.com.reservaai.core.reservations.internal.mapper.ReservationMapper;
import br.com.reservaai.core.reservations.internal.repository.ReservationDecisionRepository;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomApi;
import br.com.reservaai.core.room.RoomSummary;
import br.com.reservaai.core.shared.RequestOrigin;
import br.com.reservaai.core.shared.exceptions.ConflictException;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * Service responsible for the business rules of reservations.
 * <p>
 * Validates reservation requests, resolves the requesting user,
 * and persists new reservations of rooms or devices.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository repository;
    private final ReservationDecisionRepository decisionRepository;
    private final ReservationMapper mapper;
    private final DeviceApi deviceApi;
    private final RoomApi roomApi;
    private final UserApi userApi;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactionTemplate;

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalTime OPENING = LocalTime.of(7, 30);
    private static final LocalTime CLOSING = LocalTime.of(21, 45);


    /**
     * Initial status of a room reservation, defined by the profile of whoever creates it (RN-06).
     *
     * @param role the name of the role of the requester
     * @return {@code PENDING_WEG} for the request manager, {@code APPROVED} for WEG staff
     *         and {@code PENDING_SENAI} for everyone else
     */
    private ReservationStatus initialStatus(String role) {
        return switch (role) {
            case "MANAGEMENT" -> ReservationStatus.PENDING_WEG;
            case "WEG" -> ReservationStatus.APPROVED;
            default -> ReservationStatus.PENDING_SENAI;
        };
    }

    /**
     * Tells whether the given date falls on a Saturday or Sunday in the America/Sao_Paulo zone.
     *
     * @param date the date and time to check
     * @return {@code true} if the date is on a weekend
     */
    private boolean isWeekend(ZonedDateTime date) {
        DayOfWeek day = date.withZoneSameInstant(ZONE).getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    /**
     * Creates a new reservation with PENDING status for the requesting user after validating the request.
     * <p>
     * The rules that only look at the request (dates, hours, room or devices) are checked before the
     * transaction is opened, so an invalid request never takes a database connection or the lock.
     * </p>
     *
     * @param request  Payload containing the reservation details.
     * @param username Email or registration of the authenticated user making the request.
     * @return {@link ReservationResponse} containing details of the saved reservation.
     * @throws UsernameNotFoundException if no user is found for the given username.
     * @throws ResponseStatusException   if the request violates the reservation rules (HTTP 422).
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    public ReservationResponse create(ReservationRequest request, String username) {
        validate(request);
        return transactionTemplate.execute(status -> save(request, username));
    }

    /**
     * Saves a reservation whose request was already validated. Runs inside the transaction opened by
     * {@link #create(ReservationRequest, String)}, holding the lock of the room or category until it ends.
     *
     * @param request  the validated reservation request
     * @param username email or registration of the requester
     * @return the saved reservation
     */
    private ReservationResponse save(ReservationRequest request, String username) {
        UserSummary user = userApi.findByEmailOrRegistration(username).orElseThrow(() -> new UsernameNotFoundException("Não foi possível buscar pelo usuário!"));
        if (request.roomId() != null && !roomApi.exists(request.roomId())) {
            throw new NotFoundException("Sala não encontrada!");
        }
        ensureRoomIsAvailable(request.roomId());

        lockUntilTransactionEnds(lockKey(request));
        ensureAvailable(request);

        Reservation entity = mapper.toEntity(user.id(), request);
        if (entity.isRoom()) {
            entity.setStatus(initialStatus(userApi.findByRole(username)));
            entity.setRoomName(roomApi.findById(entity.getRoomId())
                    .map(RoomSummary::location)
                    .orElseThrow(() -> new NotFoundException("Sala não encontrada!")));
        } else {
            entity.setStatus(ReservationStatus.APPROVED);
        }

        Reservation saved = repository.save(entity);

        return mapper.toResponse(saved, saved.isRoom() ? saved.getRoomName() : "");
    }

    /**
     * Processes an approval or rejection decision for a room reservation based on its current approval stage.
     * <p>
     * Reservations pending SENAI approval are forwarded to WEG for a second decision when approved.
     * Reservations pending WEG approval are finalized when approved. Rejected reservations are immediately
     * marked as REJECTED, regardless of the approval stage.
     * </p>
     *
     * @param request       Payload containing the decision (APPROVED or REJECTED) and its justification.
     * @param username      Email or registration of the authenticated user making the decision.
     * @param reservationId UUID identifying the reservation to be decided.
     * @return {@link ReservationDecisionResponse} containing details of the recorded reservation decision.
     * @throws NotFoundException          if the reservation does not exist.
     * @throws UsernameNotFoundException  if no user is found for the given username.
     * @throws ForbiddenException         if the user does not have permission to decide at the current approval stage.
     * @throws ConflictException          if the reservation is not awaiting a decision.
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional
    public ReservationDecisionResponse approveRoomReservation(ReservationDecisionRequest request, String username, UUID reservationId) {
        Reservation reservation = repository.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reserva não encontrada!"));

        if (!reservation.isRoom()) {
            throw new NotFoundException("A reserva informada não é uma reserva de sala: " + reservationId);
        }

        if (request.decision() == Decision.REJECTED
                && (request.rejectionReason() == null || request.rejectionReason().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o motivo da recusa.");
        }

        UserSummary decidedBy = userApi.findByEmailOrRegistration(username).orElseThrow(() ->
                new UsernameNotFoundException("Não foi possível buscar pelo usuário!"));

        ApprovalStage stage = reservation.getStatus() == ReservationStatus.PENDING_WEG
                ? ApprovalStage.WEG
                : ApprovalStage.MANAGEMENT;

        switch (reservation.getStatus()) {
            case PENDING_SENAI -> {
                if (!Objects.equals(userApi.findByRole(username), ApprovalStage.MANAGEMENT.toString())) {
                    throw new ForbiddenException("Apenas o Gerenciador de Solicitações pode decidir esta reserva.");
                }

                reservation.setStatus(
                        request.decision() == Decision.APPROVED
                                ? ReservationStatus.PENDING_WEG
                                : ReservationStatus.REJECTED
                );
            }

            case PENDING_WEG -> {
                if (!Objects.equals(userApi.findByRole(username), ApprovalStage.WEG.toString())) {
                    throw new ForbiddenException("Apenas a WEG pode decidir esta reserva.");
                }

                ensureSenaiStageDone(reservation);

                reservation.setStatus(
                        request.decision() == Decision.APPROVED
                                ? ReservationStatus.APPROVED
                                : ReservationStatus.REJECTED
                );
            }

            default -> throw new ConflictException(
                    "A reserva não está aguardando uma decisão."
            );
        }

        ReservationDecision reservationDecision = decisionRepository.save(
                mapper.toDecisionEntity(request, stage, decidedBy.id(), reservation));

        repository.save(reservation);

        publishDecisionEvent(reservation, request.rejectionReason());

        return mapper.toDecisionResponse(reservationDecision);
    }

    /**
     * Checks that a reservation waiting for WEG already went through the SENAI stage.
     * Reservations created by the request manager (MANAGEMENT) start directly at the WEG stage (RN-06),
     * so they have no SENAI decision and are accepted.
     *
     * @param reservation the reservation waiting for the WEG decision
     * @throws ConflictException if the SENAI approval is missing (HTTP 409)
     */
    private void ensureSenaiStageDone(Reservation reservation) {
        boolean approvedBySenai = decisionRepository.findAllByReservation_Id(reservation.getId()).stream()
                .anyMatch(d -> d.getStage() == ApprovalStage.MANAGEMENT && d.getDecision() == Decision.APPROVED);

        boolean createdByManagement = userApi.findById(reservation.getRequesterId())
                .map(requester -> userApi.findByRole(requester.email()))
                .filter(ApprovalStage.MANAGEMENT.toString()::equals)
                .isPresent();

        if (!approvedBySenai && !createdByManagement) {
            throw new ConflictException("A reserva ainda não foi aprovada pelo SENAI.");
        }
    }

    /**
     * Publishes the event of a final decision so the requester is notified.
     * Nothing is published while the reservation is only moving to the next approval stage.
     *
     * @param reservation     the reservation after the decision
     * @param rejectionReason the justification informed when rejecting; may be {@code null}
     */
    private void publishDecisionEvent(Reservation reservation, String rejectionReason) {
        String resource = describeResource(reservation);
        var startAt = reservation.getStartAt().withZoneSameInstant(ZONE).toLocalDateTime();
        var endAt = reservation.getEndAt().withZoneSameInstant(ZONE).toLocalDateTime();

        if (reservation.getStatus() == ReservationStatus.APPROVED) {
            events.publishEvent(new ReservationApprovedEvent(
                    reservation.getId(), reservation.getRequesterId(), resource, startAt, endAt, RequestOrigin.current()));
        } else if (reservation.getStatus() == ReservationStatus.PENDING_WEG) {
            events.publishEvent(new ReservationPreApprovedEvent(reservation.getId(), reservation.getRequesterId(),
                    resource, RequestOrigin.current()));
        } else if (reservation.getStatus() == ReservationStatus.REJECTED) {
            events.publishEvent(new ReservationRejectedEvent(
                    reservation.getId(), reservation.getRequesterId(), resource, startAt, rejectionReason,
                    RequestOrigin.current()));
        }
    }

    /**
     * Describes the reserved resource for the notification e-mails.
     *
     * @param reservation the reservation
     * @return the room location, or the device category with its quantity
     */
    private String describeResource(Reservation reservation) {
        if (reservation.isRoom()) {
            return roomApi.findById(reservation.getRoomId())
                    .map(RoomSummary::location)
                    .orElse("Sala");
        }
        return reservation.getQuantity() + "x " + reservation.getDeviceCategory();
    }

    /**
     * Cancels an existing room reservation owned by the authenticated user (US-15).
     * <p>
     * The reservation must exist, must be a room reservation and must belong to the
     * requesting user, and it can only be cancelled while it is still PENDING or
     * APPROVED. Moving it to CANCELED takes it out of {@link ReservationStatus#BLOCKING}, so the
     * room period becomes free for new reservations, and a
     * {@link ReservationCancelledEvent} is published so the notification module can
     * warn the requester.
     * </p>
     *
     * @param id       Identifier of the room reservation to cancel.
     * @param username Email or registration of the authenticated user making the request.
     * @return {@link ReservationResponse} containing the reservation with CANCELED status.
     * @throws UsernameNotFoundException if no user is found for the given username.
     * @throws NotFoundException         if there is no reservation with the given id (HTTP 404).
     * @throws ForbiddenException        if the reservation belongs to another user (HTTP 403).
     * @throws ConflictException         if the reservation can no longer be cancelled (HTTP 409).
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional
    public ReservationResponse cancelReservations(UUID id, String username) {

        UserSummary user = userApi.findByEmailOrRegistration(username)
                .orElseThrow(() -> new UsernameNotFoundException("Não foi possível buscar pelo usuário!"));

        Reservation reservation = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reserva não encontrada: " + id));

        if (!reservation.isRoom()) {
            throw new NotFoundException("A reserva informada não é uma reserva de sala: " + id);
        }
        boolean owner = reservation.getRequesterId().equals(user.id());
        boolean wegCancelsApproved = "WEG".equals(userApi.findByRole(username)) && reservation.getStatus() == ReservationStatus.APPROVED;
        if (!owner && !wegCancelsApproved) {
            throw new ForbiddenException("Esta reserva pertence a outro usuário e não pode ser cancelada.");
        }

        cancelReservation(reservation);

        Reservation cancelled = repository.save(reservation);
        String requesterName = owner ? user.name()
                : userApi.findById(cancelled.getRequesterId()).map(UserSummary::name).orElse(user.name());
        events.publishEvent(new ReservationCancelledEvent(
                requesterName,
                cancelled.getStartAt().withZoneSameInstant(ZONE).toLocalDateTime(),
                cancelled.getId(),
                cancelled.getRequesterId(),
                RequestOrigin.current()
        ));

        if (cancelled.isRoom()) {
            return mapper.toResponse(cancelled, roomName(cancelled));
        } else {
            return mapper.toResponse(cancelled, "");
        }
    }

    /**
     * Administratively cancels an approved room reservation (US-17, RN-26, RN-27).
     * <p>
     * Restricted to WEG staff, who may cancel the reservation even when it was
     * created by another user. The reservation must exist, must be a room
     * reservation and must be APPROVED; any other status is rejected with
     * {@link ConflictException} (HTTP 409). Moving it to CANCELLED takes it out
     * of {@link ReservationStatus#BLOCKING}, so the room period becomes free for
     * new reservations, and a {@link ReservationCancelledEvent} is published so
     * the notification module can warn the original requester.
     * </p>
     *
     * @param id Identifier of the approved room reservation to cancel.
     * @return {@link ReservationResponse} containing the reservation with CANCELLED status.
     * @throws NotFoundException    if there is no reservation with the given id, or it is not a room reservation (HTTP 404).
     * @throws ConflictException    if the reservation is not APPROVED (HTTP 409).
     */
    @PreAuthorize("hasRole('WEG')")
    @Transactional
    public ReservationResponse cancelApprovedRoomReservation(UUID id) {

        Reservation reservation = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reserva não encontrada: " + id));

        if (!reservation.isRoom()) {
            throw new NotFoundException("A reserva informada não é uma reserva de sala: " + id);
        }
        if (reservation.getStatus() != ReservationStatus.APPROVED) {
            throw new ConflictException("Apenas reservas aprovadas podem ser canceladas por este endpoint.");
        }

        cancelReservation(reservation);
        Reservation cancelled = repository.save(reservation);

        String requesterName = userApi.findById(cancelled.getRequesterId())
                .map(UserSummary::name)
                .orElse("Solicitante");
        events.publishEvent(new ReservationCancelledEvent(
                requesterName,
                cancelled.getStartAt().withZoneSameInstant(ZONE).toLocalDateTime(),
                cancelled.getId(),
                cancelled.getRequesterId(),
                RequestOrigin.current()
        ));

        return mapper.toResponse(cancelled, roomName(cancelled));
    }

    /**
     * Cancels an existing device reservation owned by the authenticated user (US-13, US-14).
     * <p>
     * The reservation must exist, must be a device reservation and must belong to the
     * requesting user, and it can only be cancelled while it is still PENDING or
     * APPROVED. Moving it to CANCELED takes it out of {@link ReservationStatus#BLOCKING}, so the
     * reserved quantity of the device category is released back to the available stock,
     * and a {@link ReservationCancelledEvent} is published so the notification module
     * can warn the requester.
     * </p>
     *
     * @param id       Identifier of the device reservation to cancel.
     * @param username Email or registration of the authenticated user making the request.
     * @return {@link ReservationResponse} containing the reservation with CANCELED status.
     * @throws UsernameNotFoundException if no user is found for the given username.
     * @throws NotFoundException         if there is no reservation with the given id, or it is not a device reservation (HTTP 404).
     * @throws ForbiddenException        if the reservation belongs to another user (HTTP 403).
     * @throws ConflictException         if the reservation can no longer be cancelled (HTTP 409).
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional
    public ReservationResponse cancelDeviceReservations(UUID id, String username) {

        UserSummary user = userApi.findByEmailOrRegistration(username)
                .orElseThrow(() -> new UsernameNotFoundException("Não foi possível buscar pelo usuário!"));

        Reservation reservation = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reserva não encontrada: " + id));

        if (reservation.isRoom()) {
            throw new NotFoundException("A reserva informada não é uma reserva de dispositivo: " + id);
        }
        if (!reservation.getRequesterId().equals(user.id())) {
            throw new ForbiddenException("Esta reserva pertence a outro usuário e não pode ser cancelada.");
        }

        cancelReservation(reservation);

        Reservation cancelled = repository.save(reservation);
        events.publishEvent(new ReservationCancelledEvent(
                user.name(),
                cancelled.getStartAt().withZoneSameInstant(ZONE).toLocalDateTime(),
                cancelled.getId(),
                cancelled.getRequesterId(),
                RequestOrigin.current()
        ));

        return mapper.toResponse(cancelled, "");
    }

    /**
     * Cancels the reservation and translates domain rule violations into HTTP 409 Conflict.
     */
    private void cancelReservation(Reservation reservation) {
        try {
            reservation.cancel();
        } catch (IllegalStateException exception) {
            throw new ConflictException(exception.getMessage());
        }
    }

    /**
     * Validates the business rules of a reservation request.
     * <p>
     * The request must target either a room or a device category (never both),
     * device reservations need a quantity of at least 1, and the period must
     * start in the future and end after it starts.
     * </p>
     *
     * @param request Payload containing the reservation details to validate.
     * @throws ResponseStatusException if any rule is violated (HTTP 422).
     */
    private void validate(ReservationRequest request) {
        boolean room = request.roomId() != null;
        boolean device = request.deviceCategory() != null && !request.deviceCategory().isBlank();

        if (room == device) {
            throw bad("Informe a sala ou a categoria e a quantidade de dispositivos, nunca os dois.");
        }
        if (isWeekend(request.startAt()) || isWeekend(request.endAt())) {
            throw bad("Não é possível reservar aos sábados e domingos.");
        }
        if (device && !isKnownCategory(request.deviceCategory())) {
            throw bad("A categoria de dispositivo informada não existe.");
        }
        if (!withinBusinessHours(request.startAt()) || !withinBusinessHours(request.endAt())) {
            throw bad("As reservas devem ser entre 07:30 e 21:45.");
        }
        if (device && (request.quantity() == null || request.quantity() < 1)) {
            throw bad("A quantidade de dispositivos deve ser de pelo menos 1.");
        }
        if (!request.endAt().isAfter(request.startAt())) {
            throw bad("O término deve ser depois do início.");
        }
        if (!request.startAt().withZoneSameInstant(ZONE).toLocalDate()
                .equals(request.endAt().withZoneSameInstant(ZONE).toLocalDate())) {
            throw bad("A reserva deve começar e terminar no mesmo dia.");
        }
        if (!request.startAt().isAfter(ZonedDateTime.now())) {
            throw bad("O início da reserva deve ser no futuro.");
        }
    }

    /**
     * Tells whether the text is the name of a registered device category, ignoring case and spaces.
     *
     * @param category the category name sent in the request
     * @return {@code true} if the devices module knows the category
     */
    private boolean isKnownCategory(String category) {
        return deviceApi.isValidCategory(category);
    }

    /**
     * Tells whether the time of day is inside the working hours (07:30 to 21:45, São Paulo time).
     *
     * @param date the date and time to check
     * @return {@code true} if the time is inside the working hours
     */
    private boolean withinBusinessHours(ZonedDateTime date) {
        LocalTime time = date.withZoneSameInstant(ZONE).toLocalTime();
        return !time.isBefore(OPENING) && !time.isAfter(CLOSING);
    }

    /**
     * Lists the rooms that have no blocking (PENDING/APPROVED) reservation overlapping the period.
     *
     * @param startAt Start of the period.
     * @param endAt   End of the period.
     * @return Rooms free for the whole period.
     * @throws ResponseStatusException if the period is invalid (HTTP 422).
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional(readOnly = true)
    public List<AvailableRoomResponse> availableRooms(ZonedDateTime startAt, ZonedDateTime endAt) {
        validatePeriod(startAt, endAt);

        Set<UUID> busy = Set.copyOf(repository.findBusyRoomIds(ReservationStatus.BLOCKING, startAt, endAt));
        return roomApi.findAll().stream()
                .filter(RoomSummary::isAvailable)
                .filter(room -> !busy.contains(room.id()))
                .map(room -> new AvailableRoomResponse(room.id(), room.location()))
                .toList();
    }

    /**
     * Counts the units of a device category that are free for the period:
     * total stock minus the quantity held by blocking reservations that overlap it.
     *
     * @param category Device category (e.g. TABLET).
     * @param startAt  Start of the period.
     * @param endAt    End of the period.
     * @return Free units, never negative.
     * @throws ResponseStatusException if the category or period is invalid (HTTP 422).
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional(readOnly = true)
    public AvailableDevicesResponse availableDevices(String category, ZonedDateTime startAt, ZonedDateTime endAt) {
        if (category == null || category.isBlank()) {
            throw bad("Informe a categoria do dispositivo.");
        }
        String normalized = category.trim().toUpperCase(Locale.ROOT);
        if (startAt == null || endAt == null) {
            return new AvailableDevicesResponse((int) deviceApi.countByDeviceCategories(normalized));
        }
        validatePeriod(startAt, endAt);
        return new AvailableDevicesResponse(freeUnits(normalized, startAt, endAt));
    }

    /**
     * Retrieves all approved reservations (rooms and devices) scheduled from the start of the
     * current month up to twelve months ahead.
     *
     * @return a list of approved reservations
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional(readOnly = true)
    public List<ReservationResponse> viewMonthlyReservations() {
        ZonedDateTime start = ZonedDateTime.now(ZONE).withDayOfMonth(1)
                .toLocalDate().atStartOfDay(ZONE);

        List<Reservation> reservations =
                repository.findReservationsByStatusBetween(ReservationStatus.APPROVED, start, start.plusMonths(12));

        Map<UUID, String> roomNames = roomNames(reservations);

        return reservations.stream()
                .map(reservation -> {
                    if (reservation.isRoom()) {
                        String roomLocation = roomNames.get(reservation.getRoomId());
                        if (roomLocation == null) {
                            roomLocation = reservation.getRoomName() != null
                                    ? reservation.getRoomName()
                                    : "Sala não encontrada";
                        }
                        return mapper.toResponse(reservation, roomLocation);
                    }
                    return mapper.toResponse(reservation, "");
                })
                .collect(Collectors.toList());
    }

    /**
     * Makes sure the requested room or devices are still free for the period.
     *
     * @param request the reservation request being validated
     * @throws ResponseStatusException HTTP 409 when the room is taken or there are not enough units.
     */
    private void ensureAvailable(ReservationRequest request) {
        if (request.roomId() != null) {
            if (repository.existsRoomConflict(request.roomId(), ReservationStatus.BLOCKING, request.startAt(), request.endAt())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A sala já está reservada nesse período");
            }
            return;
        }

        int free = freeUnits(request.deviceCategory().trim(), request.startAt(), request.endAt());
        if (request.quantity() > free) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    free == 0
                            ? "Não há unidades disponíveis nesse período"
                            : "Quantidade máxima disponível nesse período: " + free);
        }
    }

    /**
     * Calculates how many devices of a category are free in a period.
     *
     * @param category the category of the device
     * @param startAt the start date and time of the period
     * @param endAt the end date and time of the period
     * @return the number of free devices, never less than zero
     */
    private int freeUnits(String category, ZonedDateTime startAt, ZonedDateTime endAt) {
        String normalized = category.trim().toUpperCase(Locale.ROOT);
        long total = deviceApi.countByDeviceCategories(normalized);
        long reserved = repository.sumReservedQuantity(normalized, ReservationStatus.BLOCKING, startAt, endAt);
        return (int) Math.max(0, total - reserved);
    }

    /**
     * Checks if the period is valid. Both dates must be filled in
     * and the end date must be after the start date.
     *
     * @param startAt the start date and time of the period
     * @param endAt the end date and time of the period
     * @throws ResponseStatusException if the period is invalid
     */
    private void validatePeriod(ZonedDateTime startAt, ZonedDateTime endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw bad("O término deve ser depois do início.");
        }
    }

    /**
     * Builds an HTTP 422 exception for an invalid reservation request.
     *
     * @param message Description of the violated rule.
     * @return {@link ResponseStatusException} with status 422 and the given message.
     */
    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }

    /**
     * Finds all reservations of the logged-in user, from the newest to the oldest.
     *
     * @param username the user's email or registration number
     * @return the list of the user's reservations
     * @throws UsernameNotFoundException if the user is not found
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional(readOnly = true)
    public List<ReservationResponse> myReservations(String username) {
        UserSummary user = userApi.findByEmailOrRegistration(username).orElseThrow(() -> new UsernameNotFoundException("Não foi possível buscar pelo usuário!"));

        List<Reservation> reservations = repository.findByRequesterIdOrderByStartAtDesc(user.id());
        return mapper.toResponseList(reservations, roomNames(reservations), Map.of(), rejectionReasons(reservations));
    }

    /**
     * Loads the rejection justification for every rejected reservation in a single query.
     *
     * @param reservations reservations to inspect
     * @return map of reservation id to rejection reason
     */
    private Map<UUID, String> rejectionReasons(List<Reservation> reservations) {
        List<UUID> rejectedIds = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.REJECTED)
                .map(Reservation::getId)
                .toList();
        if (rejectedIds.isEmpty()) {
            return Map.of();
        }
        return decisionRepository.findAllByReservation_IdInAndDecision(rejectedIds, Decision.REJECTED).stream()
                .filter(d -> d.getRejectionReason() != null)
                .collect(Collectors.toMap(
                        d -> d.getReservation().getId(),
                        ReservationDecision::getRejectionReason,
                        (first, second) -> second
                ));
    }

    /**
     * Finds the pending room reservations that the given user is allowed to review.
     * MANAGEMENT sees only the reservations made by SENAI users; WEG sees all of them.
     *
     * @param username email or registration of the user making the request
     * @return the pending room reservations the user can review
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT')")
    @Transactional(readOnly = true)
    public List<ReservationResponse> searchPendingReservations(String username) {
        String role = userApi.findByRole(username);

        if (role.equals("MANAGEMENT")) {
            List<UUID> senaiUsers = userApi.findIdsByRole("SENAI");
            if (senaiUsers.isEmpty()) return List.of();

            return withRequesters(
                    repository.findByRoomIdIsNotNullAndStatusAndRequesterIdInOrderByStartAtDesc(ReservationStatus.PENDING_SENAI, senaiUsers));
        }

        return withRequesters(repository.findByRoomIdIsNotNullAndStatusOrderByStartAt(ReservationStatus.PENDING_WEG));
    }

    /**
     * Finds all approved room reservations. Only WEG users can see them (checked by method security).
     *
     * @return the approved room reservations
     */
    @PreAuthorize("hasRole('WEG')")
    @Transactional(readOnly = true)
    public List<ReservationResponse> searchApprovedReservations() {
        return withRequesters(repository.findByRoomIdIsNotNullAndStatusOrderByStartAt(ReservationStatus.APPROVED));
    }

    /**
     * Maps the reservations to responses that include the room name and the name and role of the requester.
     *
     * @param reservations the reservations to map
     * @return the mapped responses
     */
    private List<ReservationResponse> withRequesters(List<Reservation> reservations) {
        Set<UUID> requesterIds = reservations.stream()
                .map(Reservation::getRequesterId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, UserSummary> requesters = userApi.findAllByIds(requesterIds).stream()
                .collect(Collectors.toMap(UserSummary::id, user -> user, (first, second) -> first));

        return mapper.toResponseList(reservations, roomNames(reservations), requesters);
    }

    /**
     * Creates a map with the ID and the name of the rooms used by the reservations, loading them in a single query.
     *
     * @param reservations the reservations whose rooms are needed
     * @return a map where the key is the room ID and the value is the room name
     */
    private Map<UUID, String> roomNames(List<Reservation> reservations) {
        Set<UUID> roomIds = reservations.stream()
                .map(Reservation::getRoomId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return roomApi.findAllByIds(roomIds).stream()
                .collect(Collectors.toMap(RoomSummary::id, RoomSummary::location, (first, second) -> first));
    }

    /**
     * Resolves the name of the room of a reservation, preferring the current room data and
     * falling back to the snapshot taken when the reservation was created, so reservations of
     * removed rooms keep their name.
     *
     * @param reservation the room reservation
     * @return the current room location, the snapshot name, or a fallback label when neither exists
     */
    private String roomName(Reservation reservation) {
        return roomApi.findById(reservation.getRoomId())
                .map(RoomSummary::location)
                .orElseGet(() -> reservation.getRoomName() != null
                        ? reservation.getRoomName()
                        : "Sala não encontrada");
    }
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    private void ensureRoomIsAvailable(UUID roomId) {
        if (roomId == null) {
            return;
        }
        roomApi.findById(roomId)
                .filter(room -> !room.isAvailable())
                .ifPresent(room -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "A sala está indisponível para reservas");
                });
    }

    private String lockKey(ReservationRequest request) {
        if (request.roomId() != null) {
            return "room:" + request.roomId();
        }
        return "device:" + request.deviceCategory().trim().toUpperCase(Locale.ROOT);
    }

    private void lockUntilTransactionEnds(String key) {
        ReentrantLock lock = locks.computeIfAbsent(key, k -> new ReentrantLock());
        lock.lock();
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            lock.unlock();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                lock.unlock();
            }
        });
    }
}
