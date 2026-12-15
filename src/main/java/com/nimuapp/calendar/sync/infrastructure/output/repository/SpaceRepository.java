package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Space;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpaceRepository extends JpaRepository<Space, UUID> {

    List<Space> findByAssetId(UUID assetId);
}
