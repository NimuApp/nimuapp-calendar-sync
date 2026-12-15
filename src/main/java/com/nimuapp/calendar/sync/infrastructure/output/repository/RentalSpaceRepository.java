package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.RentalSpace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RentalSpaceRepository extends JpaRepository<RentalSpace, UUID> {
}
