package com.nimuapp.calendar.sync.infrastructure.output.repository.entity;

import com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity.BaseEntity;
import com.nimuapp.calendar.sync.domain.enums.SpaceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Space of a rental (table of nimuapp-api), copied from the spaces of the asset when the rental is created. */
@Entity
@Table(name = "rental_space")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RentalSpace extends BaseEntity {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column
    @Builder.Default
    private Boolean wasWatched = false;

    @Column(name = "rental_id", nullable = false)
    private UUID rentalId;

    @Column(nullable = false)
    private String name;

    private String icon;

    private String category;

    @Column(nullable = false)
    private Integer timeLimit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpaceType type;
}
