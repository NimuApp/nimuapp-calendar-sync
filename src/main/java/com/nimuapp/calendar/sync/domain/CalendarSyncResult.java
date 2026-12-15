package com.nimuapp.calendar.sync.domain;

import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** What the sync of one calendar did. Saved with the calendar so the app can show which reservations failed. */
@Getter
@Setter
public class CalendarSyncResult {

    private CalendarSyncStatus status;
    private int created;
    private int updated;
    private int cancelled;
    private int restored;
    private int unchanged;
    private int ignored;
    private final List<FailedReservation> failed = new ArrayList<>();
    /** The calendar came without reservations, so the future ones were not cancelled (see the sync use case). */
    private boolean cancellationsSkipped;

    public void addFailed(CalendarEvent event, String reason) {
        failed.add(new FailedReservation(event.dateFrom(), event.dateTo(), reason));
    }

    /** Counters and failed reservations, as they are saved for the app (lastSyncResult in nimuapp-api). */
    public Detail detail() {
        return new Detail(created, updated, cancelled, restored, unchanged, ignored, failed);
    }

    public record FailedReservation(LocalDate dateFrom, LocalDate dateTo, String reason) {
    }

    public record Detail(int created, int updated, int cancelled, int restored, int unchanged, int ignored,
                         List<FailedReservation> failed) {
    }
}
