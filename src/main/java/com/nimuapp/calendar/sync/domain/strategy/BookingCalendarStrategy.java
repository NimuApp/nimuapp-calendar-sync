package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import org.springframework.stereotype.Component;

/**
 * Booking.com: every event comes as "CLOSED - Not available", reservations and closed dates alike, without
 * guest data, so all of them are taken as reservations. The host should export only the booked dates.
 */
@Component
public class BookingCalendarStrategy implements CalendarSourceStrategy {

    @Override
    public CalendarSource source() {
        return CalendarSource.BOOKING;
    }

    @Override
    public boolean matches(String host) {
        return CalendarSourceStrategy.hostOf(host, "booking.com");
    }

    @Override
    public boolean isReservation(CalendarEvent event) {
        return true;
    }
}
