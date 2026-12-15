package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.domain.enums.SubscriptionStatus;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    /** Last subscription of the user in the status, as nimuapp-api picks it. */
    Optional<Subscription> findFirstByUserIdAndStatusOrderByCreatedDateDesc(UUID userId, SubscriptionStatus status);
}
