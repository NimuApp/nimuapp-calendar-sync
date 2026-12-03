package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.AssetCalendarSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

public interface AssetCalendarSyncRepository extends JpaRepository<AssetCalendarSync, UUID> {

    /** PENDING (or stuck since before staleLimit) to IN_PROGRESS in one statement, so only one delivery wins it. */
    @Modifying
    @Query("""
    UPDATE AssetCalendarSync s
    SET s.syncStatus = :inProgress, s.syncStatusDate = :now
    WHERE s.assetId = :assetId
    AND (s.syncStatus = :pending OR (s.syncStatus = :inProgress AND s.syncStatusDate < :staleLimit))
    """)
    int claim(@Param("assetId") UUID assetId,
              @Param("now") LocalDateTime now,
              @Param("staleLimit") LocalDateTime staleLimit,
              @Param("pending") CalendarSyncStatus pending,
              @Param("inProgress") CalendarSyncStatus inProgress);

    @Modifying
    @Query("""
    UPDATE AssetCalendarSync s
    SET s.syncStatus = :to, s.syncStatusDate = :now
    WHERE s.assetId = :assetId AND s.syncStatus IN :from
    """)
    int moveStatus(@Param("assetId") UUID assetId,
                   @Param("from") Collection<CalendarSyncStatus> from,
                   @Param("to") CalendarSyncStatus to,
                   @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
    UPDATE AssetCalendarSync s
    SET s.syncStatus = :failed, s.syncStatusDate = :now, s.lastSyncDate = :now, s.lastSyncMessage = :message
    WHERE s.assetId = :assetId AND s.syncStatus IN :from
    """)
    int fail(@Param("assetId") UUID assetId,
             @Param("from") Collection<CalendarSyncStatus> from,
             @Param("failed") CalendarSyncStatus failed,
             @Param("message") String message,
             @Param("now") LocalDateTime now);
}
