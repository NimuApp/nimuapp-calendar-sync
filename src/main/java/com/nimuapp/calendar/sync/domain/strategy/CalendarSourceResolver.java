package com.nimuapp.calendar.sync.domain.strategy;

import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Picks the strategy of a calendar from its saved source (detected by nimuapp-api when it was connected). */
@Component
public class CalendarSourceResolver {

    private final Map<CalendarSource, CalendarSourceStrategy> bySource = new EnumMap<>(CalendarSource.class);

    public CalendarSourceResolver(List<CalendarSourceStrategy> strategies) {
        strategies.forEach(strategy -> bySource.put(strategy.source(), strategy));
        for (CalendarSource source : CalendarSource.values()) {
            if (!bySource.containsKey(source)) {
                throw new IllegalStateException("No calendar strategy for source " + source);
            }
        }
    }

    public CalendarSourceStrategy resolve(CalendarSource source) {
        return bySource.getOrDefault(source, bySource.get(CalendarSource.OTHER));
    }
}
