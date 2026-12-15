package com.nimuapp.calendar.sync.infrastructure.output.repository;

import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
}
