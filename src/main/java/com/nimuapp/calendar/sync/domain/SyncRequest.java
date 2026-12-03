package com.nimuapp.calendar.sync.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 * Message that nimuapp-api publishes when it queues a sync. Without calendarId every calendar of the property
 * left PENDING is synced (sync of the property); with it, only that calendar.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SyncRequest(UUID assetId, UUID calendarId) {

    public boolean isProperty() {
        return calendarId == null;
    }
}
