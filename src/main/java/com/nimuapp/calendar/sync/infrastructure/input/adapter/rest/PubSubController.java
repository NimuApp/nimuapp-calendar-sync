package com.nimuapp.calendar.sync.infrastructure.input.adapter.rest;

import com.nimuapp.calendar.sync.application.port.input.CalendarSyncInputPort;
import com.nimuapp.calendar.sync.domain.PubSubPushRequest;
import com.nimuapp.calendar.sync.domain.SyncRequest;
import com.nimuapp.calendar.sync.domain.config.CalendarSyncProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Receives the syncs queued by nimuapp-api (Pub/Sub push). A 200 acknowledges the message; a 500 makes Pub/Sub
 * deliver it again, which is only asked for errors a retry could fix and until the last attempt.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class PubSubController {

    private final CalendarSyncInputPort calendarSyncInputPort;
    private final CalendarSyncProperties properties;
    private final JsonMapper jsonMapper;

    @PostMapping("/pub-sub/push")
    public ResponseEntity<Void> sync(@RequestBody PubSubPushRequest pushRequest) {
        SyncRequest request;
        try {
            byte[] data = Base64.getDecoder().decode(pushRequest.getMessage().getData());
            request = jsonMapper.readValue(new String(data, StandardCharsets.UTF_8), SyncRequest.class);
            if (request.assetId() == null) {
                throw new IllegalArgumentException("assetId is required");
            }
        } catch (RuntimeException exception) {
            // A retry would fail the same way
            log.error("Invalid calendar sync message, it is discarded: {}", exception.getMessage());
            return ResponseEntity.ok().build();
        }

        int attempt = pushRequest.getDeliveryAttempt() != null ? pushRequest.getDeliveryAttempt() : 1;
        log.info("Calendar sync of {} (attempt {})", request, attempt);
        try {
            calendarSyncInputPort.sync(request);
            return ResponseEntity.ok().build();
        } catch (RuntimeException exception) {
            log.error("Calendar sync of {} failed (attempt {})", request, attempt, exception);
        }
        try {
            if (attempt >= properties.getMaxDeliveryAttempts()) {
                calendarSyncInputPort.fail(request);
                return ResponseEntity.ok().build();
            }
            calendarSyncInputPort.release(request);
        } catch (RuntimeException exception) {
            log.error("The state of the calendar sync of {} could not be saved", request, exception);
        }
        return ResponseEntity.internalServerError().build();
    }
}
