package com.nimuapp.calendar.sync.domain;

import com.nimuapp.calendar.sync.domain.enums.RentalStatus;

import java.time.LocalDate;
import java.util.UUID;

/** Rental imported from an external calendar; calendarId is null when its calendar was deleted. */
public record SyncedRental(UUID id, UUID calendarId, String externalUid, LocalDate dateFrom, LocalDate dateTo,
                           RentalStatus status) {
}
