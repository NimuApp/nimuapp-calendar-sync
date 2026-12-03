package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** User of nimuapp-api, only to check that the guest of the synced rentals exists. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class User {
    @Id
    private UUID id;
}
