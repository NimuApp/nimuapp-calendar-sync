package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** User of nimuapp-api, only read: the guest of the synced rentals and the device of the push notifications. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class User {
    @Id
    private UUID id;

    @Column(name = "fcm_token")
    private String fcmToken;
}
