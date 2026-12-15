package com.nimuapp.calendar.sync.domain;

import com.nimuapp.calendar.sync.domain.enums.CalendarSource;

import java.util.UUID;

/** Calendar connected to a property. The url has a secret token, so it is never logged. */
public record CalendarToSync(UUID id, UUID assetId, UUID hostId, boolean assetActive, String url, CalendarSource source) {
}
