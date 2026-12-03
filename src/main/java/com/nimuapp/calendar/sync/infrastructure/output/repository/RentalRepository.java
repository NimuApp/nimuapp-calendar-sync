package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Rental;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RentalRepository extends JpaRepository<Rental, UUID> {

    /** Rentals imported from an external calendar. */
    List<Rental> findByCalendarId(UUID calendarId);

    Optional<Rental> findByAssetIdAndExternalUid(UUID assetId, String externalUid);

    /** Same rule as nimuapp-api: cancelled rentals do not count, and a check-out day can be the next check-in. */
    @Query("""
    SELECT COUNT(r) > 0
    FROM Rental r
    WHERE r.assetId = :assetId
    AND r.status <> com.nimuapp.calendar.sync.domain.enums.RentalStatus.CANCELLED
    AND r.dateFrom < :dateTo
    AND r.dateTo > :dateFrom
    AND (:excludeRentalId IS NULL OR r.id <> :excludeRentalId)
    """)
    boolean existsOverlappingRental(@Param("assetId") UUID assetId,
                                    @Param("dateFrom") LocalDate dateFrom,
                                    @Param("dateTo") LocalDate dateTo,
                                    @Param("excludeRentalId") UUID excludeRentalId);
}
