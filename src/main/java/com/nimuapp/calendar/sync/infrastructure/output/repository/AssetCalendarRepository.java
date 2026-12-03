package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.AssetCalendar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AssetCalendarRepository extends JpaRepository<AssetCalendar, UUID> {

    /** PENDING (or stuck since before staleLimit) to IN_PROGRESS in one statement, so only one delivery wins it. */
    @Modifying
    @Query("""
    UPDATE AssetCalendar c
    SET c.syncStatus = :inProgress, c.syncStatusDate = :now
    WHERE c.id = :id
    AND (c.syncStatus = :pending OR (c.syncStatus = :inProgress AND c.syncStatusDate < :staleLimit))
    """)
    int claim(@Param("id") UUID id,
              @Param("now") LocalDateTime now,
              @Param("staleLimit") LocalDateTime staleLimit,
              @Param("pending") CalendarSyncStatus pending,
              @Param("inProgress") CalendarSyncStatus inProgress);

    @Query("SELECT c.id FROM AssetCalendar c WHERE c.assetId = :assetId AND c.syncStatus = :status ORDER BY c.createdDate")
    List<UUID> findIdsByAssetIdAndSyncStatus(@Param("assetId") UUID assetId, @Param("status") CalendarSyncStatus status);

    @Query("SELECT c.syncStatus FROM AssetCalendar c WHERE c.assetId = :assetId AND c.syncStatus IS NOT NULL")
    List<CalendarSyncStatus> findSyncStatusesByAssetId(@Param("assetId") UUID assetId);

    @Modifying
    @Query("""
    UPDATE AssetCalendar c
    SET c.syncStatus = :to, c.syncStatusDate = :now
    WHERE c.id = :id AND c.syncStatus IN :from
    """)
    int moveStatus(@Param("id") UUID id,
                   @Param("from") Collection<CalendarSyncStatus> from,
                   @Param("to") CalendarSyncStatus to,
                   @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
    UPDATE AssetCalendar c
    SET c.syncStatus = :to, c.syncStatusDate = :now
    WHERE c.assetId = :assetId AND c.syncStatus IN :from
    """)
    int moveStatusByAssetId(@Param("assetId") UUID assetId,
                            @Param("from") Collection<CalendarSyncStatus> from,
                            @Param("to") CalendarSyncStatus to,
                            @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
    UPDATE AssetCalendar c
    SET c.syncStatus = :failed, c.syncStatusDate = :now, c.lastSyncDate = :now, c.lastSyncMessage = :message,
        c.lastSyncResult = NULL
    WHERE c.id = :id AND c.syncStatus IN :from
    """)
    int fail(@Param("id") UUID id,
             @Param("from") Collection<CalendarSyncStatus> from,
             @Param("failed") CalendarSyncStatus failed,
             @Param("message") String message,
             @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
    UPDATE AssetCalendar c
    SET c.syncStatus = :failed, c.syncStatusDate = :now, c.lastSyncDate = :now, c.lastSyncMessage = :message,
        c.lastSyncResult = NULL
    WHERE c.assetId = :assetId AND c.syncStatus IN :from
    """)
    int failByAssetId(@Param("assetId") UUID assetId,
                      @Param("from") Collection<CalendarSyncStatus> from,
                      @Param("failed") CalendarSyncStatus failed,
                      @Param("message") String message,
                      @Param("now") LocalDateTime now);
}
