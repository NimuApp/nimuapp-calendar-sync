package com.nimuapp.calendar.sync.domain;

import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import com.nimuapp.calendar.sync.domain.enums.RentalStatus;

import java.time.LocalDate;
import java.util.UUID;

/** Reservation of an external calendar to create as a rental, the same way nimuapp-api creates it. */
public record NewRental(UUID assetId, UUID calendarId, String externalUid, CalendarSource source, UUID customerId, String customerName,
                        LocalDate dateFrom, LocalDate dateTo, RentalStatus status) {
}
