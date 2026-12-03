package com.nimuapp.calendar.sync.infrastructure.output.adapter;

import com.nimuapp.calendar.sync.application.port.output.CalendarFeedOutPort;
import com.nimuapp.calendar.sync.domain.config.CalendarSyncProperties;
import com.nimuapp.calendar.sync.domain.CalendarEvent;
import com.nimuapp.calendar.sync.domain.strategy.CalendarSourceStrategy;
import com.nimuapp.calendar.sync.domain.exception.CalendarSyncException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.data.ParserException;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Component;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.util.CompatibilityHints;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Downloads and reads the iCal calendar of a link,: only https links of the
 * allowed domains are downloaded, redirects included, so the server cannot be pointed to internal addresses.
 * The link has a secret token, so only its host is logged.
 */
@Slf4j
@Service
public class CalendarFeedOutAdapter implements CalendarFeedOutPort {

    private static final int MAX_REDIRECTS = 3;
    private static final String USER_AGENT = "Mozilla/5.0 (compatible; NimuApp calendar sync)";

    static {
        // Platforms do not always follow the iCal spec strictly
        CompatibilityHints.setHintEnabled(CompatibilityHints.KEY_RELAXED_PARSING, true);
        CompatibilityHints.setHintEnabled(CompatibilityHints.KEY_RELAXED_UNFOLDING, true);
    }

    private final CalendarSyncProperties properties;
    private final HttpClient client;
    /** Downloads run apart so they can be stopped when they pass the total download time. */
    private final ExecutorService downloads = Executors.newVirtualThreadPerTaskExecutor();

    public CalendarFeedOutAdapter(CalendarSyncProperties properties) {
        this.properties = properties;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                // Redirects are followed by hand to check every hop against the allowed domains
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @PreDestroy
    void close() {
        downloads.shutdownNow();
        client.close();
    }

    @Override
    public List<CalendarEvent> download(String url) {
        // Checked again: the allowed domains could have changed since the calendar was connected
        URI uri = validate(url);
        Future<List<CalendarEvent>> download = downloads.submit(() -> fetch(uri));
        try {
            return download.get(properties.getDownloadTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (TimeoutException exception) {
            download.cancel(true);
            log.warn("Calendar of {} took more than {} s to download", uri.getHost(), properties.getDownloadTimeoutSeconds());
            throw new CalendarSyncException("The calendar took too long to download");
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new CalendarSyncException("The calendar link could not be downloaded", exception.getCause());
        } catch (InterruptedException exception) {
            download.cancel(true);
            Thread.currentThread().interrupt();
            throw new CalendarSyncException("The calendar link could not be downloaded", exception);
        }
    }

    private List<CalendarEvent> fetch(URI uri) {
        String host = uri.getHost();
        try {
            URI current = uri;
            for (int redirects = 0; ; redirects++) {
                HttpRequest request = HttpRequest.newBuilder(current)
                        .timeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "text/calendar, */*")
                        .GET()
                        .build();
                HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                int status = response.statusCode();
                if (status >= 300 && status < 400) {
                    response.body().close();
                    Optional<String> location = response.headers().firstValue("Location");
                    if (location.isEmpty() || redirects >= MAX_REDIRECTS) {
                        throw new CalendarSyncException("The calendar link could not be downloaded");
                    }
                    current = current.resolve(location.get());
                    checkAllowed(current);
                    continue;
                }
                if (status != 200) {
                    response.body().close();
                    log.warn("Calendar of {} answered with status {}", host, status);
                    throw new CalendarSyncException(
                            "The calendar link could not be downloaded, check that it is still valid");
                }
                return parse(readLimited(response.body()), host);
            }
        } catch (IOException exception) {
            log.warn("Calendar of {} could not be downloaded: {}", host, exception.getMessage());
            throw new CalendarSyncException("The calendar link could not be downloaded", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CalendarSyncException("The calendar link could not be downloaded", exception);
        }
    }

    private URI validate(String url) {
        String value = url != null ? url.trim() : "";
        if (value.regionMatches(true, 0, "webcal://", 0, "webcal://".length())) {
            value = "https://" + value.substring("webcal://".length());
        }
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException exception) {
            throw new CalendarSyncException("The calendar link is not valid");
        }
        checkAllowed(uri);
        return uri;
    }

    private void checkAllowed(URI uri) {
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            throw new CalendarSyncException("The calendar link must be an https link");
        }
        if (uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) {
            throw new CalendarSyncException("The calendar link is not valid");
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        boolean allowed = properties.getAllowedDomains().stream()
                .map(domain -> domain.trim().toLowerCase(Locale.ROOT))
                .filter(domain -> !domain.isEmpty())
                .anyMatch(domain -> CalendarSourceStrategy.hostOf(host, domain));
        if (!allowed) {
            throw new CalendarSyncException("Calendars of " + host + " are not supported");
        }
    }

    private String readLimited(InputStream body) throws IOException {
        try (body) {
            byte[] bytes = body.readNBytes(properties.getMaxSizeBytes() + 1);
            if (bytes.length > properties.getMaxSizeBytes()) {
                throw new CalendarSyncException("The calendar is too big");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private List<CalendarEvent> parse(String content, String host) {
        Calendar calendar;
        try {
            calendar = new CalendarBuilder().build(new StringReader(content));
        } catch (IOException | ParserException exception) {
            log.warn("Calendar of {} could not be read: {}", host, exception.getMessage());
            throw new CalendarSyncException("The link does not return a valid calendar", exception);
        }
        List<CalendarEvent> events = new ArrayList<>();
        List<VEvent> vEvents = calendar.getComponents(Component.VEVENT);
        for (VEvent vEvent : vEvents) {
            LocalDate dateFrom = toDate(value(vEvent, Property.DTSTART));
            if (dateFrom == null) {
                continue;
            }
            LocalDate dateTo = toDate(value(vEvent, Property.DTEND));
            if (dateTo == null || !dateTo.isAfter(dateFrom)) {
                // An all-day event without end lasts one day
                dateTo = dateFrom.plusDays(1);
            }
            String uid = value(vEvent, Property.UID);
            events.add(new CalendarEvent(
                    uid != null && !uid.isBlank() ? uid.trim() : "nouid-" + dateFrom + "-" + dateTo,
                    value(vEvent, Property.SUMMARY),
                    value(vEvent, Property.DESCRIPTION),
                    dateFrom,
                    dateTo));
        }
        return events;
    }

    private static String value(VEvent event, String name) {
        return event.<Property>getProperty(name).map(Property::getValue).orElse(null);
    }

    /** DTSTART/DTEND come as a date (20261203) or a date-time (20261203T150000Z); the date part is used. */
    private static LocalDate toDate(String value) {
        if (value == null || value.length() < 8) {
            return null;
        }
        try {
            return LocalDate.parse(value.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
