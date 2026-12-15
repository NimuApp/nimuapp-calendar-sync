package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Airbnb: reservations come as "Reserved" with the reservation link in the description; blocked dates come as
 * "Airbnb (Not available)" without description (they include the reservations of other platforms synced into
 * Airbnb, which are synced from their own calendar). The guest name is not included.
 */
@Component
public class AirbnbCalendarStrategy implements CalendarSourceStrategy {

    /** airbnb.com and the country domains (airbnb.mx, airbnb.co.uk...). */
    private static final Pattern HOST = Pattern.compile("^(.+\\.)?airbnb\\.[a-z.]+$");

    @Override
    public CalendarSource source() {
        return CalendarSource.AIRBNB;
    }

    @Override
    public boolean matches(String host) {
        return HOST.matcher(host).matches();
    }

    @Override
    public boolean isReservation(CalendarEvent event) {
        // The reservation link does not depend on the language of the calendar (locale param of the link)
        return (event.description() != null && event.description().contains("/hosting/reservations/"))
                || "Reserved".equalsIgnoreCase(event.summary());
    }
}
