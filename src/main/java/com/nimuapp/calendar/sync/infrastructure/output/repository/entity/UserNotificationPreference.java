package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.domain.enums.NotificationPreferenceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** A kind of notification turned on or off by a user in nimuapp-api, only read. */
@Entity
@Table(name = "user_notification_preferences")
@Getter
@NoArgsConstructor
public class UserNotificationPreference {
    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_preference_type", nullable = false)
    private NotificationPreferenceType notificationPreferenceType;

    @Column(nullable = false)
    private Boolean enabled;
}
