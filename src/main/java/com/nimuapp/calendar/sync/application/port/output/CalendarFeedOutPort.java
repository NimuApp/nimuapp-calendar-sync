package com.nimuapp.calendar.sync.application.port.output;

import com.nimuapp.calendar.sync.domain.CalendarEvent;

import java.util.List;

public interface CalendarFeedOutPort {

    /**
     * Downloads and reads the calendar of the link.
     *
     * @throws com.nimuapp.calendar.sync.domain.exception.CalendarSyncException when the link is not allowed or the
     *         calendar cannot be downloaded or read
     */
    List<CalendarEvent> download(String url);
}
