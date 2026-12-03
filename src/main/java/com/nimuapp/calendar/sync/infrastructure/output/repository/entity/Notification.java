package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity.BaseEntity;
import com.nimuapp.calendar.sync.domain.enums.NotificationAction;
import com.nimuapp.calendar.sync.domain.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Notification of nimuapp-api: it is listed in the app, besides being sent as a push notification. */
@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class Notification extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String body;

    @Column
    private String detail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private NotificationAction action;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "is_archived", nullable = false)
    private boolean archived;
}
