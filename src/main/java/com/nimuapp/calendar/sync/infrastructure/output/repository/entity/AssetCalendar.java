package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity.BaseEntity;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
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

/** External calendar connected to an asset (table of nimuapp-api). The url is never logged. */
@Entity
@Table(name = "asset_calendar")
@Getter
@Setter
@NoArgsConstructor
public class AssetCalendar extends BaseEntity {
    @Id
    private UUID id;

    @Column(name = "asset_id", nullable = false)
    private UUID assetId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CalendarSource source;

    @Enumerated(EnumType.STRING)
    private CalendarSyncStatus syncStatus;

    /** When syncStatus changed to PENDING or IN_PROGRESS, to find stuck syncs. */
    private LocalDateTime syncStatusDate;

    private LocalDateTime lastSyncDate;

    @Column(length = 1000)
    private String lastSyncMessage;

    /** Counters and failed reservations of the last sync, as JSON. */
    @Column(columnDefinition = "text")
    private String lastSyncResult;
}
