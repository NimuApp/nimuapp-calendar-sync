package com.nimuapp.calendar.sync.common.infrastructure.output.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Audit columns of the tables of nimuapp-api; this service fills them itself (no user, see SYSTEM_USER). */
@Getter
@Setter
@MappedSuperclass
public abstract class BaseEntity {

    public static final String SYSTEM_USER = "system-calendar-sync";

    @Column(name = "created_by", nullable = false, updatable = false)
    private String createdBy;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @Column(name = "updated_date")
    private LocalDateTime updatedDate;

    public void created(LocalDateTime now) {
        this.createdBy = SYSTEM_USER;
        this.createdDate = now;
    }

    public void updated(LocalDateTime now) {
        this.updatedBy = SYSTEM_USER;
        this.updatedDate = now;
    }
}
