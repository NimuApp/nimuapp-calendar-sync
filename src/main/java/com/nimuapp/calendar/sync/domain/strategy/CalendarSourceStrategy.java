package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;

/**
 * How the calendar of a platform is read: each platform marks reservations and blocked dates in its own way
 * (and some include the guest name). Same rules as nimuapp-api had when it imported them.
 */
public interface CalendarSourceStrategy {

    CalendarSource source();

    /** Whether the link host (e.g. www.airbnb.com) belongs to this platform. */
    boolean matches(String host);

    /** Whether the event is a reservation; blocked dates (manual or synced from another platform) are not. */
    boolean isReservation(CalendarEvent event);

    /** Guest name when the platform includes it, otherwise null. */
    default String guestName(CalendarEvent event) {
        return null;
    }

    static boolean hostOf(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }
}
