package com.nimuapp.calendar.sync.application.service;

import com.nimuapp.calendar.sync.application.port.input.CalendarSyncInputPort;
import com.nimuapp.calendar.sync.application.port.output.CalendarFeedOutPort;
import com.nimuapp.calendar.sync.application.port.output.CalendarOutPort;
import com.nimuapp.calendar.sync.application.port.output.PropertyLockOutPort;
import com.nimuapp.calendar.sync.application.port.output.SyncNotificationOutPort;
import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.CalendarSyncResult;
import com.nimuapp.calendar.sync.domain.CalendarToSync;
import com.nimuapp.calendar.sync.domain.NewRental;
import com.nimuapp.calendar.sync.domain.SyncRequest;
import com.nimuapp.calendar.sync.domain.SyncedRental;
import com.nimuapp.calendar.sync.domain.config.CalendarSyncProperties;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.domain.enums.RentalStatus;
import com.nimuapp.calendar.sync.domain.exception.CalendarSyncException;
import com.nimuapp.calendar.sync.domain.strategy.CalendarSourceResolver;
import com.nimuapp.calendar.sync.domain.strategy.CalendarSourceStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Syncs the external calendars connected in nimuapp-api: the platform (Airbnb, Vrbo, Booking.com...) is the
 * source of truth of the imported reservations. For each calendar:
 * <ul>
 *   <li>new reservations are created, with the same validations as a rental created in the app;</li>
 *   <li>changed dates are updated (an active rental only changes its check-out day);</li>
 *   <li>reservations that left the calendar and have not started are cancelled;</li>
 *   <li>cancelled rentals that come back to the calendar are restored.</li>
 * </ul>
 * A reservation that cannot be synced does not stop the rest: it is reported and the calendar is left as PARTIAL.
 * The calendar is downloaded without holding anything; only the changes to the rentals hold the lock of the
 * property, so they never run at the same time as another sync or a rental created or edited in the app.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarSyncUseCase implements CalendarSyncInputPort {

    static final String OVERLAP = "It overlaps another reservation of the property";
    static final String ACTIVE_DATE_FROM_CHANGED =
            "The reservation is already active and its check-in changed, change its dates manually";
    static final String NOT_SYNCED = "The calendar could not be synced";
    private static final Set<RentalStatus> NOT_STARTED = Set.of(RentalStatus.DRAFT, RentalStatus.PENDING, RentalStatus.READY);

    private final CalendarOutPort calendarOutPort;
    private final CalendarFeedOutPort calendarFeedOutPort;
    private final PropertyLockOutPort propertyLockOutPort;
    private final CalendarSourceResolver calendarSourceResolver;
    private final CalendarSyncProperties properties;
    private final SyncNotificationOutPort syncNotificationOutPort;

    @Override
    public void sync(SyncRequest request) {
        CalendarSyncStatus status;
        if (request.isProperty()) {
            status = syncProperty(request.assetId());
        } else if (calendarOutPort.claimCalendar(request.calendarId(), staleLimit())) {
            status = syncCalendar(request.calendarId());
        } else {
            log.info("Calendar {} is not pending (already synced or being synced), the message is skipped", request.calendarId());
            return;
        }
        notifyFinished(request, status);
    }

    @Override
    public void release(SyncRequest request) {
        if (request.isProperty()) {
            calendarOutPort.releaseProperty(request.assetId());
        } else {
            calendarOutPort.releaseCalendar(request.calendarId());
        }
    }

    @Override
    public void fail(SyncRequest request) {
        if (request.isProperty()) {
            calendarOutPort.failProperty(request.assetId(), NOT_SYNCED);
        } else {
            calendarOutPort.failCalendar(request.calendarId(), NOT_SYNCED);
        }
        notifyFinished(request, CalendarSyncStatus.FAILED);
    }

    /** Push notification to the user who asked for it; a notification that fails never fails the sync. */
    private void notifyFinished(SyncRequest request, CalendarSyncStatus status) {
        if (status == null || !request.isNotified()) {
            return;
        }
        try {
            syncNotificationOutPort.notifyFinished(request, status);
        } catch (RuntimeException exception) {
            log.error("The sync of asset {} could not be notified to user {}", request.assetId(), request.requestedBy(),
                    exception);
        }
    }

    /**
     * The calendars of the property are synced one after the other; the property is left with the worst result,
     * which is returned (null if the message was skipped).
     */
    private CalendarSyncStatus syncProperty(UUID assetId) {
        if (!calendarOutPort.claimProperty(assetId, staleLimit())) {
            log.info("Property {} is not pending (already synced or being synced), the message is skipped", assetId);
            return null;
        }
        for (UUID calendarId : calendarOutPort.findPendingCalendarIds(assetId)) {
            if (calendarOutPort.claimCalendar(calendarId, staleLimit())) {
                syncCalendar(calendarId);
            }
        }
        List<CalendarSyncStatus> statuses = calendarOutPort.findCalendarStatuses(assetId).stream()
                .filter(CalendarSyncStatus::isFinished)
                .toList();
        long failed = statuses.stream().filter(status -> status == CalendarSyncStatus.FAILED).count();
        long partial = statuses.stream().filter(status -> status == CalendarSyncStatus.PARTIAL).count();
        CalendarSyncStatus status = failed > 0 ? CalendarSyncStatus.FAILED
                : partial > 0 ? CalendarSyncStatus.PARTIAL
                : CalendarSyncStatus.SUCCESS;
        calendarOutPort.savePropertyResult(assetId, status, propertyMessage(failed, partial));
        log.info("Property {} synced: {} calendar(s), {} failed, {} partial", assetId, statuses.size(), failed, partial);
        return status;
    }

    private static String propertyMessage(long failed, long partial) {
        StringBuilder message = new StringBuilder();
        if (failed > 0) {
            message.append(failed).append(" calendar(s) could not be synced");
        }
        if (partial > 0) {
            if (!message.isEmpty()) {
                message.append(". ");
            }
            message.append(partial).append(" calendar(s) have reservations that could not be synced");
        }
        return message.isEmpty() ? null : message.toString();
    }

    /** The calendar is already IN_PROGRESS (claimed by this delivery). Returns its result, null if it was deleted. */
    private CalendarSyncStatus syncCalendar(UUID calendarId) {
        Optional<CalendarToSync> found = calendarOutPort.findCalendar(calendarId);
        if (found.isEmpty()) {
            log.info("Calendar {} was deleted before its sync", calendarId);
            return null;
        }
        CalendarToSync calendar = found.get();
        try {
            UUID guestId = guestId();
            if (!calendar.assetActive()) {
                return saveFailed(calendar, "The property is not active");
            }
            if (!calendarOutPort.hasValidSubscription(calendar.hostId())) {
                return saveFailed(calendar, "The subscription of the host is not active");
            }
            CalendarSourceStrategy strategy = calendarSourceResolver.resolve(calendar.source());
            List<CalendarEvent> events = calendarFeedOutPort.download(calendar.url());
            CalendarSyncResult result = propertyLockOutPort.runLocked(calendar.assetId(),
                    () -> syncReservations(calendar, strategy, events, guestId));
            result.setStatus(result.getFailed().isEmpty() && !result.isCancellationsSkipped()
                    ? CalendarSyncStatus.SUCCESS
                    : CalendarSyncStatus.PARTIAL);
            calendarOutPort.saveCalendarResult(calendar.id(), result.getStatus(), message(result), result);
            log.info("Calendar {} ({}) synced: {} created, {} updated, {} cancelled, {} restored, {} unchanged, "
                            + "{} ignored, {} failed", calendar.id(), calendar.source(), result.getCreated(),
                    result.getUpdated(), result.getCancelled(), result.getRestored(), result.getUnchanged(),
                    result.getIgnored(), result.getFailed().size());
            return result.getStatus();
        } catch (CalendarSyncException exception) {
            return saveFailed(calendar, exception.getMessage());
        }
    }

    private UUID guestId() {
        UUID guestId = properties.getGuestUserId();
        if (guestId == null || !calendarOutPort.userExists(guestId)) {
            log.error("The guest user of the synced rentals (NIMU_CALENDARS_GUESTUSERID) is not configured or does not exist");
            throw new CalendarSyncException("Calendar sync is not available");
        }
        return guestId;
    }

    /** Nothing of the calendar is changed; its rentals stay as they are. */
    private CalendarSyncStatus saveFailed(CalendarToSync calendar, String message) {
        log.warn("Calendar {} ({}) not synced: {}", calendar.id(), calendar.source(), message);
        calendarOutPort.saveCalendarResult(calendar.id(), CalendarSyncStatus.FAILED, message, null);
        return CalendarSyncStatus.FAILED;
    }

    private CalendarSyncResult syncReservations(CalendarToSync calendar, CalendarSourceStrategy strategy,
                                                List<CalendarEvent> events, UUID guestId) {
        LocalDate today = LocalDate.now();
        CalendarSyncResult result = new CalendarSyncResult();
        Map<String, CalendarEvent> reservations = new LinkedHashMap<>();
        for (CalendarEvent event : events) {
            if (strategy.isReservation(event)) {
                reservations.putIfAbsent(event.uid(), event);
            } else {
                result.setIgnored(result.getIgnored() + 1);
            }
        }

        for (CalendarEvent event : reservations.values()) {
            if (event.dateTo().isBefore(today)) {
                result.setIgnored(result.getIgnored() + 1);
                continue;
            }
            try {
                syncReservation(calendar, strategy, event, guestId, today, result);
            } catch (RuntimeException exception) {
                log.warn("Reservation {} - {} of calendar {} not synced: {}", event.dateFrom(), event.dateTo(),
                        calendar.id(), exception.getMessage());
                result.addFailed(event, "It could not be synced: " + exception.getMessage());
            }
        }

        cancelMissing(calendar, reservations, today, result);
        return result;
    }

    private void syncReservation(CalendarToSync calendar, CalendarSourceStrategy strategy, CalendarEvent event,
                                 UUID guestId, LocalDate today, CalendarSyncResult result) {
        Optional<SyncedRental> found = calendarOutPort.findRental(calendar.assetId(), event.uid());
        if (found.isEmpty()) {
            if (calendarOutPort.overlaps(calendar.assetId(), event.dateFrom(), event.dateTo(), null)) {
                result.addFailed(event, OVERLAP);
                return;
            }
            calendarOutPort.createRental(new NewRental(calendar.assetId(), calendar.id(), event.uid(), calendar.source(), guestId,
                    strategy.guestName(event), event.dateFrom(), event.dateTo(),
                    isInProgress(event.dateFrom(), event.dateTo(), today) ? RentalStatus.ACTIVE : RentalStatus.DRAFT));
            result.setCreated(result.getCreated() + 1);
            return;
        }

        SyncedRental rental = found.get();
        if (rental.calendarId() == null) {
            // Its calendar was deleted and the link connected again: it is linked back
            calendarOutPort.linkRental(rental.id(), calendar.id(), calendar.source());
        } else if (!rental.calendarId().equals(calendar.id())) {
            // Imported from another calendar of the property, that calendar keeps it updated
            result.setUnchanged(result.getUnchanged() + 1);
            return;
        }

        boolean datesChanged = !rental.dateFrom().equals(event.dateFrom()) || !rental.dateTo().equals(event.dateTo());
        switch (rental.status()) {
            case CANCELLED -> {
                // The platform has it again (it is the source of truth), whoever cancelled it
                if (calendarOutPort.overlaps(calendar.assetId(), event.dateFrom(), event.dateTo(), rental.id())) {
                    result.addFailed(event, OVERLAP);
                    return;
                }
                calendarOutPort.updateRental(rental.id(), event.dateFrom(), event.dateTo(),
                        isInProgress(event.dateFrom(), event.dateTo(), today) ? RentalStatus.ACTIVE : RentalStatus.DRAFT);
                result.setRestored(result.getRestored() + 1);
            }
            case ACTIVE -> {
                if (!rental.dateFrom().equals(event.dateFrom())) {
                    result.addFailed(event, ACTIVE_DATE_FROM_CHANGED);
                } else if (!rental.dateTo().equals(event.dateTo())) {
                    // The stay was extended or shortened
                    if (calendarOutPort.overlaps(calendar.assetId(), rental.dateFrom(), event.dateTo(), rental.id())) {
                        result.addFailed(event, OVERLAP);
                        return;
                    }
                    calendarOutPort.updateRental(rental.id(), rental.dateFrom(), event.dateTo(), RentalStatus.ACTIVE);
                    result.setUpdated(result.getUpdated() + 1);
                } else {
                    result.setUnchanged(result.getUnchanged() + 1);
                }
            }
            case DRAFT, PENDING, READY -> {
                if (!datesChanged) {
                    result.setUnchanged(result.getUnchanged() + 1);
                    return;
                }
                if (calendarOutPort.overlaps(calendar.assetId(), event.dateFrom(), event.dateTo(), rental.id())) {
                    result.addFailed(event, OVERLAP);
                    return;
                }
                calendarOutPort.updateRental(rental.id(), event.dateFrom(), event.dateTo(),
                        isInProgress(event.dateFrom(), event.dateTo(), today) ? RentalStatus.ACTIVE : rental.status());
                result.setUpdated(result.getUpdated() + 1);
            }
            // Completed (or inactive / expired) rentals are history, they are not changed
            default -> result.setUnchanged(result.getUnchanged() + 1);
        }
    }

    /** Reservations of this calendar that are no longer in it and have not started are cancelled. */
    private void cancelMissing(CalendarToSync calendar, Map<String, CalendarEvent> reservations, LocalDate today,
                               CalendarSyncResult result) {
        List<SyncedRental> missing = calendarOutPort.findRentals(calendar.id()).stream()
                .filter(rental -> NOT_STARTED.contains(rental.status()))
                .filter(rental -> rental.dateFrom().isAfter(today))
                .filter(rental -> !reservations.containsKey(rental.externalUid()))
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        if (reservations.isEmpty()) {
            // A calendar without any reservation is more likely an error of the platform than every reservation
            // cancelled at once, so nothing is cancelled and the calendar is left as PARTIAL to be checked
            log.warn("Calendar {} came without reservations, {} future rental(s) not cancelled", calendar.id(), missing.size());
            result.setCancellationsSkipped(true);
            return;
        }
        for (SyncedRental rental : missing) {
            try {
                calendarOutPort.updateRental(rental.id(), rental.dateFrom(), rental.dateTo(), RentalStatus.CANCELLED);
                result.setCancelled(result.getCancelled() + 1);
            } catch (RuntimeException exception) {
                log.warn("Rental {} of calendar {} could not be cancelled: {}", rental.id(), calendar.id(), exception.getMessage());
                result.getFailed().add(new CalendarSyncResult.FailedReservation(rental.dateFrom(), rental.dateTo(),
                        "It left the calendar but could not be cancelled"));
            }
        }
    }

    private static String message(CalendarSyncResult result) {
        StringBuilder message = new StringBuilder();
        if (!result.getFailed().isEmpty()) {
            message.append(result.getFailed().size()).append(" reservation(s) could not be synced");
        }
        if (result.isCancellationsSkipped()) {
            if (!message.isEmpty()) {
                message.append(". ");
            }
            message.append("The calendar has no reservations, the future ones were not cancelled");
        }
        return message.isEmpty() ? null : message.toString();
    }

    private LocalDateTime staleLimit() {
        return LocalDateTime.now().minusMinutes(properties.getSyncStaleMinutes());
    }

    /** dateTo is the check-out day, so the rental is still in progress on it (same rule as nimuapp-api). */
    private static boolean isInProgress(LocalDate dateFrom, LocalDate dateTo, LocalDate today) {
        return !dateFrom.isAfter(today) && !dateTo.isBefore(today);
    }
}
