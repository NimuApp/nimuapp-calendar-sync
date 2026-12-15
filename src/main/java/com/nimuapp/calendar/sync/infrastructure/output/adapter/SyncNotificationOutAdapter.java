package com.nimuapp.calendar.sync.infrastructure.output.adapter;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.nimuapp.calendar.sync.application.port.output.SyncNotificationOutPort;
import com.nimuapp.calendar.sync.domain.SyncRequest;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.domain.enums.Language;
import com.nimuapp.calendar.sync.domain.enums.NotificationAction;
import com.nimuapp.calendar.sync.domain.enums.NotificationPreferenceType;
import com.nimuapp.calendar.sync.domain.enums.NotificationType;
import com.nimuapp.calendar.sync.infrastructure.output.repository.AssetCalendarRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.AssetRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.NotificationRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.UserNotificationPreferenceRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.UserPreferenceRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.UserRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Asset;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.AssetCalendar;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Notification;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.User;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.UserPreference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Push notification of a finished sync, like the ones of nimuapp-api and nimuapp-cronjob: in the language of the
 * user, only if the user has the RESERVATION notifications turned on, saved in the notification list of the app
 * and sent to the device (fcm token). The app opens the calendars of the property (action ASSET_CALENDAR).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyncNotificationOutAdapter implements SyncNotificationOutPort {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final UserNotificationPreferenceRepository userNotificationPreferenceRepository;
    private final NotificationRepository notificationRepository;
    private final AssetRepository assetRepository;
    private final AssetCalendarRepository assetCalendarRepository;
    private final MessageSource messageSource;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyFinished(SyncRequest request, CalendarSyncStatus status) {
        UUID userId = request.requestedBy();
        // Same rule as nimuapp-cronjob: without the preference saved, the notification is off
        boolean enabled = userNotificationPreferenceRepository
                .findByUserIdAndNotificationPreferenceType(userId, NotificationPreferenceType.RESERVATION)
                .map(preference -> Boolean.TRUE.equals(preference.getEnabled()))
                .orElse(false);
        if (!enabled) {
            log.info("User {} has the reservation notifications off, the sync of asset {} is not notified",
                    userId, request.assetId());
            return;
        }
        Optional<Asset> asset = assetRepository.findById(request.assetId());
        if (asset.isEmpty()) {
            return;
        }

        Locale locale = Locale.forLanguageTag(userPreferenceRepository.findByUserId(userId)
                .map(UserPreference::getPreferredLanguage)
                .orElse(Language.EN)
                .name()
                .toLowerCase(Locale.ROOT));
        String subject = asset.get().getName();
        if (request.calendarId() != null) {
            String calendarName = assetCalendarRepository.findById(request.calendarId())
                    .map(AssetCalendar::getName)
                    .orElse(null);
            if (calendarName != null) {
                subject = messageSource.getMessage("notification.calendar.sync.link",
                        new Object[]{calendarName, subject}, locale);
            }
        }
        String key = switch (status) {
            case SUCCESS -> "success";
            case PARTIAL -> "partial";
            default -> "failed";
        };
        String title = messageSource.getMessage("notification.calendar.sync." + key + ".title", null, locale);
        String body = messageSource.getMessage("notification.calendar.sync." + key + ".body", new Object[]{subject}, locale);

        save(userId, request.assetId(), title, body);
        send(userId, request.assetId(), title, body);
    }

    private void save(UUID userId, UUID assetId, String title, String body) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setType(NotificationType.ACTIVITY);
        notification.setAction(NotificationAction.ASSET_CALENDAR);
        notification.setEntityId(assetId);
        notification.created(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    private void send(UUID userId, UUID assetId, String title, String body) {
        String fcmToken = userRepository.findById(userId).map(User::getFcmToken).orElse(null);
        if (fcmToken == null || fcmToken.isBlank()) {
            log.info("User {} has no device for push notifications, it is only saved in the list", userId);
            return;
        }
        if (FirebaseApp.getApps().isEmpty()) {
            log.warn("Firebase is not configured, the push notification of the sync of asset {} is not sent", assetId);
            return;
        }
        Message message = Message.builder()
                .setToken(fcmToken)
                .setNotification(com.google.firebase.messaging.Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .putAllData(Map.of(
                        "type", NotificationType.ACTIVITY.name(),
                        "entityId", assetId.toString(),
                        "action", NotificationAction.ASSET_CALENDAR.name(),
                        "detail", "null"))
                .build();
        try {
            String response = FirebaseMessaging.getInstance().send(message);
            log.info("Sync of asset {} notified to user {}: {}", assetId, userId, response);
        } catch (FirebaseMessagingException exception) {
            log.error("Push notification of the sync of asset {} to user {} not sent: {}", assetId, userId,
                    exception.getMessage());
        }
    }
}
