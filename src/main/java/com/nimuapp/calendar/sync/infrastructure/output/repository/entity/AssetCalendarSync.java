package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity.BaseEntity;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/** Sync of all the calendars of an asset, one row per asset (table of nimuapp-api). */
@Entity
@Table(name = "asset_calendar_sync")
@Getter
@Setter
@NoArgsConstructor
public class AssetCalendarSync extends BaseEntity {
    @Id
    @Column(name = "asset_id")
    private UUID assetId;

    @Enumerated(EnumType.STRING)
    private CalendarSyncStatus syncStatus;

    private LocalDateTime syncStatusDate;

    private LocalDateTime lastSyncDate;

    @Column(length = 1000)
    private String lastSyncMessage;
}
