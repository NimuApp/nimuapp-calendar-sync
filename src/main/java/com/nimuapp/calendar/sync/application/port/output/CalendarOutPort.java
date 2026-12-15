package com.nimuapp.calendar.sync.application.port.output;

import com.nimuapp.calendar.sync.domain.CalendarSyncResult;
import com.nimuapp.calendar.sync.domain.CalendarToSync;
import com.nimuapp.calendar.sync.domain.NewRental;
import com.nimuapp.calendar.sync.domain.SyncedRental;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.domain.enums.RentalStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Calendars, rentals and sync states, each call in its own transaction. */
public interface CalendarOutPort {

    // Sync states

    /**
     * Moves the calendar from PENDING (or from a stuck PENDING / IN_PROGRESS started before staleLimit) to
     * IN_PROGRESS. Only one delivery can claim it.
     */
    boolean claimCalendar(UUID calendarId, LocalDateTime staleLimit);

    /** Same as {@link #claimCalendar} for the sync of the whole property. */
    boolean claimProperty(UUID assetId, LocalDateTime staleLimit);

    List<UUID> findPendingCalendarIds(UUID assetId);

    /** Current states of the calendars of the property. */
    List<CalendarSyncStatus> findCalendarStatuses(UUID assetId);

    void saveCalendarResult(UUID calendarId, CalendarSyncStatus status, String message, CalendarSyncResult result);

    void savePropertyResult(UUID assetId, CalendarSyncStatus status, String message);

    /** IN_PROGRESS back to PENDING. */
    void releaseCalendar(UUID calendarId);

    /** IN_PROGRESS back to PENDING, for the property and its calendars. */
    void releaseProperty(UUID assetId);

    /** PENDING or IN_PROGRESS to FAILED. */
    void failCalendar(UUID calendarId, String message);

    /** PENDING or IN_PROGRESS to FAILED, for the property and its calendars. */
    void failProperty(UUID assetId, String message);

    // Data of the sync

    Optional<CalendarToSync> findCalendar(UUID calendarId);

    boolean userExists(UUID userId);

    boolean hasValidSubscription(UUID hostId);

    Optional<SyncedRental> findRental(UUID assetId, String externalUid);

    List<SyncedRental> findRentals(UUID calendarId);

    boolean overlaps(UUID assetId, LocalDate dateFrom, LocalDate dateTo, UUID excludeRentalId);

    void createRental(NewRental rental);

    void linkRental(UUID rentalId, UUID calendarId, CalendarSource source);

    void updateRental(UUID rentalId, LocalDate dateFrom, LocalDate dateTo, RentalStatus status);
}
