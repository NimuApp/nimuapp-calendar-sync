package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.domain.enums.NotificationPreferenceType;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.UserNotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserNotificationPreferenceRepository extends JpaRepository<UserNotificationPreference, UUID> {
    Optional<UserNotificationPreference> findByUserIdAndNotificationPreferenceType(UUID userId,
                                                                                   NotificationPreferenceType type);
}
