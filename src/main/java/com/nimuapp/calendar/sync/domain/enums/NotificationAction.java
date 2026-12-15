package com.nimuapp.calendar.sync.domain.enums;

/** Same values as nimuapp-api: the screen the app opens from the notification. */
public enum NotificationAction {
    RENTAL_SPACE,
    RENTAL,
    CO_HOST,
    SUBSCRIPTION,
    /** Calendars of a property (entityId = asset id). */
    ASSET_CALENDAR
}
