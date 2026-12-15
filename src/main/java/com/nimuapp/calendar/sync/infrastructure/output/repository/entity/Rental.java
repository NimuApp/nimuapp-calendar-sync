package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity.BaseEntity;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import com.nimuapp.calendar.sync.domain.enums.RentalPlatform;
import com.nimuapp.calendar.sync.domain.enums.RentalStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/** Rental of nimuapp-api, only with the columns the sync reads or fills (the others keep their defaults). */
@Entity
@Table(name = "rental")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rental extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "asset_id", nullable = false)
    private UUID assetId;

    @Column(nullable = false)
    private LocalDate dateFrom;

    @Column(nullable = false)
    private LocalDate dateTo;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    private String customerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private RentalPlatform platform = RentalPlatform.WEB;

    /** Token of the public media link, generated on creation (as nimuapp-api does). */
    @Column(length = 64)
    private String mediaToken;

    /** External calendar the rental was imported from; null when it was created in the app or its calendar was deleted. */
    @Column(name = "calendar_id")
    private UUID calendarId;

    /** UID of the reservation in the external calendar (iCal). */
    @Column(name = "external_uid")
    private String externalUid;

    /** Platform of the calendar it was imported from; kept when the calendar is deleted. Null if created in the app. */
    @Enumerated(EnumType.STRING)
    @Column(name = "source", length = 20)
    private CalendarSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RentalStatus status;
}
