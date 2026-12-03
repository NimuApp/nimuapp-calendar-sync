package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import org.springframework.stereotype.Component;

/**
 * Any other platform allowed in nimu.calendars.allowed-domains: every event is taken as a reservation.
 * It is the fallback of the resolver, so it matches no host by itself.
 */
@Component
public class GenericCalendarStrategy implements CalendarSourceStrategy {

    @Override
    public CalendarSource source() {
        return CalendarSource.OTHER;
    }

    @Override
    public boolean matches(String host) {
        return false;
    }

    @Override
    public boolean isReservation(CalendarEvent event) {
        return true;
    }
}
