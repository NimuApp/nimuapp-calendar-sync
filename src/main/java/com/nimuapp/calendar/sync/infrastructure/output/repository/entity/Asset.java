package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** Asset of nimuapp-api, only read. */
@Entity
@Table(name = "asset")
@Getter
@NoArgsConstructor
public class Asset {
    @Id
    private UUID id;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "host_id", nullable = false)
    private UUID hostId;

    @Column(nullable = false)
    private String name;
}
