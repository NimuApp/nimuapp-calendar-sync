package com.nimuapp.calendar.sync.application.port.input;

import com.nimuapp.calendar.sync.domain.SyncRequest;

public interface CalendarSyncInputPort {

    /**
     * Syncs the calendar (or every pending calendar of the property) of the request. A request that is no longer
     * PENDING (already synced, or being synced by another delivery) is skipped. Errors that a retry could fix
     * are thrown, so the message is delivered again.
     */
    void sync(SyncRequest request);

    /** Leaves the request PENDING again after an error, so the next delivery of the message can claim it. */
    void release(SyncRequest request);

    /** Leaves the request FAILED after its last delivery. */
    void fail(SyncRequest request);
}
