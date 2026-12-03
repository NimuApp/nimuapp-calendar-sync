package com.nimuapp.calendar.sync.domain.exception;

/**
 * The calendar cannot be synced for a reason that a retry does not fix (link not allowed, calendar that cannot be
 * downloaded or read...). The calendar is left as FAILED with this message, which the app shows.
 */
public class CalendarSyncException extends RuntimeException {
    public CalendarSyncException(String message) {
        super(message);
    }

    public CalendarSyncException(String message, Throwable cause) {
        super(message, cause);
    }
}
