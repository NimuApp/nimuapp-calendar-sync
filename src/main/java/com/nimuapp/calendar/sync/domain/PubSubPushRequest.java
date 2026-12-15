package com.nimuapp.calendar.sync.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Body of a Pub/Sub push; deliveryAttempt is only sent when the subscription has a dead-letter policy. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PubSubPushRequest {

    private Integer deliveryAttempt;
    private Message message;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Message {
        private String data;
        private String messageId;
    }
}
