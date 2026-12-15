package com.nimuapp.calendar.sync.domain.enums;

/** Who asked for the sync in nimuapp-api (same values as there). */
public enum CalendarSyncTrigger {
    /** Daily sync of the properties of a user, launched when the app is opened. */
    AUTO,
    /** Sync of every calendar of a property asked by the user. */
    MANUAL,
    /** Sync of one calendar: connected, link changed or asked by the user. */
    LINK
}
