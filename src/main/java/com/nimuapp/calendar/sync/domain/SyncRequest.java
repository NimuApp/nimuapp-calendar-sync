package com.nimuapp.calendar.sync.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncTrigger;

import java.util.UUID;

/**
 * Message that nimuapp-api publishes when it queues a sync. Without calendarId every calendar of the property
 * left PENDING is synced (sync of the property); with it, only that calendar. trigger says who asked for it, and
 * requestedBy is the user who gets the push notification when it finishes (none for the automatic sync).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SyncRequest(UUID assetId, UUID calendarId, CalendarSyncTrigger trigger, UUID requestedBy) {

    /** Every sync asked by a user is notified; the automatic one is not. */
    public boolean isNotified() {
        return requestedBy != null && trigger != CalendarSyncTrigger.AUTO;
    }

    public boolean isProperty() {
        return calendarId == null;
    }
}
