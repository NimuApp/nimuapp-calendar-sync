package com.nimuapp.calendar.sync.domain.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Settings of the sync of the external calendars (iCal links of Airbnb, Vrbo, Booking.com...). They can be
 * overridden with nimu.calendars.* properties or the matching env vars.
 */
@ConfigurationProperties(prefix = "nimu.calendars")
@Getter
@Setter
public class CalendarSyncProperties {
    /**
     * Guest (customer) of the synced rentals, since the calendars do not identify the guest as a user.
     * Env var NIMU_CALENDARS_GUESTUSERID, set in each cloudbuild yaml.
     */
    private UUID guestUserId;

    /** Only https links of these domains (or their subdomains) are downloaded. Env var: NIMU_CALENDARS_ALLOWEDDOMAINS. */
    private List<String> allowedDomains = new ArrayList<>(List.of("airbnb.com", "vrbo.com", "booking.com"));

    private int connectTimeoutSeconds = 10;

    /** Time until the platform starts answering. */
    private int readTimeoutSeconds = 20;

    /**
     * Total time of a download, body included: a platform that sends the calendar too slowly cannot hold the
     * sync. Env var: NIMU_CALENDARS_DOWNLOADTIMEOUTSECONDS.
     */
    private int downloadTimeoutSeconds = 60;

    /** Calendars bigger than this are rejected (a property calendar is a few KB). */
    private int maxSizeBytes = 2 * 1024 * 1024;

    /**
     * A sync PENDING or IN_PROGRESS for longer than this is taken as stuck (the instance stopped or the message
     * was lost), so it can be claimed again. Same value as nimuapp-api. Env var: NIMU_CALENDARS_SYNCSTALEMINUTES.
     */
    private int syncStaleMinutes = 15;

    /**
     * Deliveries of a message before the sync is left as FAILED. Pub/Sub only counts them when the subscription
     * has a dead-letter policy. Env var: NIMU_CALENDARS_MAXDELIVERYATTEMPTS.
     */
    private int maxDeliveryAttempts = 3;
}
