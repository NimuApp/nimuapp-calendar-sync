package com.nimuapp.calendar.sync.domain.enums;

/**
 * State of the sync of a calendar or of a property (same values as nimuapp-api). nimuapp-api leaves it PENDING
 * when it queues the sync; this service moves it to IN_PROGRESS and then to its result.
 */
public enum CalendarSyncStatus {
    /** Queued, waiting for this service. */
    PENDING,
    /** Being synced. */
    IN_PROGRESS,
    /** Every reservation of the calendar is up to date. */
    SUCCESS,
    /** Some reservations could not be created or updated (e.g. they overlap another rental); the rest were. */
    PARTIAL,
    /** The calendar was not synced: it could not be downloaded, or the property or its subscription is not active. */
    FAILED;

    public boolean isFinished() {
        return this == SUCCESS || this == PARTIAL || this == FAILED;
    }
}
