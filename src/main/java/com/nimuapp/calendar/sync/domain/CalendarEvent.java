package com.nimuapp.calendar.sync.domain;

import java.time.LocalDate;

/**
 * Event of an external calendar, independent of the iCal library. dateTo is the check-out day (iCal DTEND),
 * the same meaning as Rental.dateTo.
 */
public record CalendarEvent(String uid, String summary, String description, LocalDate dateFrom, LocalDate dateTo) {
}
