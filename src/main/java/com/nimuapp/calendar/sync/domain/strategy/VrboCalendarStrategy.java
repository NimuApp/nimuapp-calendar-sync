package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Vrbo (formerly HomeAway): reservations come as "Reserved - {guest first name}" and blocked dates as "Blocked"
 * (they include the reservations of other platforms synced into Vrbo).
 */
@Component
public class VrboCalendarStrategy implements CalendarSourceStrategy {

    private static final String RESERVED = "reserved";

    @Override
    public CalendarSource source() {
        return CalendarSource.VRBO;
    }

    @Override
    public boolean matches(String host) {
        return CalendarSourceStrategy.hostOf(host, "vrbo.com") || CalendarSourceStrategy.hostOf(host, "homeaway.com");
    }

    @Override
    public boolean isReservation(CalendarEvent event) {
        return event.summary() != null && event.summary().trim().toLowerCase(Locale.ROOT).startsWith(RESERVED);
    }

    @Override
    public String guestName(CalendarEvent event) {
        String summary = event.summary();
        int separator = summary != null ? summary.indexOf('-') : -1;
        if (separator < 0) {
            return null;
        }
        String name = summary.substring(separator + 1).trim();
        return name.isEmpty() ? null : name;
    }
}
