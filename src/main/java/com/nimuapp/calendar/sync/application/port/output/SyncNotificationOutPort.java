package com.nimuapp.calendar.sync.application.port.output;

import com.nimuapp.calendar.sync.domain.SyncRequest;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;

/** Push notification to the user who asked for a sync, when it finishes. */
public interface SyncNotificationOutPort {
    void notifyFinished(SyncRequest request, CalendarSyncStatus status);
}
