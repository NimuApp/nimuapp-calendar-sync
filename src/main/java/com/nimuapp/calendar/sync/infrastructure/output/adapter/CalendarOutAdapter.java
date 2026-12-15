package com.nimuapp.calendar.sync.infrastructure.output.adapter;

import com.nimuapp.calendar.sync.application.port.output.CalendarOutPort;
import com.nimuapp.calendar.sync.domain.CalendarSyncResult;
import com.nimuapp.calendar.sync.domain.CalendarToSync;
import com.nimuapp.calendar.sync.domain.NewRental;
import com.nimuapp.calendar.sync.domain.SyncedRental;
import com.nimuapp.calendar.sync.domain.enums.CalendarSource;
import com.nimuapp.calendar.sync.domain.enums.CalendarSyncStatus;
import com.nimuapp.calendar.sync.domain.enums.RentalPlatform;
import com.nimuapp.calendar.sync.domain.enums.RentalStatus;
import com.nimuapp.calendar.sync.domain.enums.SubscriptionStatus;
import com.nimuapp.calendar.sync.domain.enums.SubscriptionType;
import com.nimuapp.calendar.sync.infrastructure.output.repository.AssetCalendarRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.AssetCalendarSyncRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.AssetRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.RentalRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.RentalSpaceRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.SpaceRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.SubscriptionRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.UserRepository;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Asset;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.AssetCalendar;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.AssetCalendarSync;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Rental;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.RentalSpace;
import com.nimuapp.calendar.sync.infrastructure.output.repository.entity.Subscription;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Every call runs in its own transaction (REQUIRES_NEW): the changes to the rentals are made while another
 * transaction holds the lock of the property (see PropertyLockOutAdapter), and each one is committed on its own,
 * so a reservation that fails does not undo the others.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarOutAdapter implements CalendarOutPort {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<CalendarSyncStatus> RUNNING = Set.of(CalendarSyncStatus.PENDING, CalendarSyncStatus.IN_PROGRESS);
    private static final Set<CalendarSyncStatus> IN_PROGRESS = Set.of(CalendarSyncStatus.IN_PROGRESS);

    private final AssetCalendarRepository assetCalendarRepository;
    private final AssetCalendarSyncRepository assetCalendarSyncRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final RentalRepository rentalRepository;
    private final RentalSpaceRepository rentalSpaceRepository;
    private final SpaceRepository spaceRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final JsonMapper jsonMapper;

    /** Same margin as nimuapp-api (nimu.subscription.expiration-grace-hours). */
    @Value("${nimu.subscription.expiration-grace-hours:24}")
    private long expirationGraceHours;

    // Sync states

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimCalendar(UUID calendarId, LocalDateTime staleLimit) {
        return assetCalendarRepository.claim(calendarId, LocalDateTime.now(), staleLimit,
                CalendarSyncStatus.PENDING, CalendarSyncStatus.IN_PROGRESS) > 0;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimProperty(UUID assetId, LocalDateTime staleLimit) {
        return assetCalendarSyncRepository.claim(assetId, LocalDateTime.now(), staleLimit,
                CalendarSyncStatus.PENDING, CalendarSyncStatus.IN_PROGRESS) > 0;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public List<UUID> findPendingCalendarIds(UUID assetId) {
        return assetCalendarRepository.findIdsByAssetIdAndSyncStatus(assetId, CalendarSyncStatus.PENDING);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public List<CalendarSyncStatus> findCalendarStatuses(UUID assetId) {
        return assetCalendarRepository.findSyncStatusesByAssetId(assetId);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveCalendarResult(UUID calendarId, CalendarSyncStatus status, String message, CalendarSyncResult result) {
        assetCalendarRepository.findById(calendarId).ifPresent(calendar -> {
            LocalDateTime now = LocalDateTime.now();
            calendar.setSyncStatus(status);
            calendar.setSyncStatusDate(now);
            calendar.setLastSyncDate(now);
            calendar.setLastSyncMessage(message);
            calendar.setLastSyncResult(result != null ? jsonMapper.writeValueAsString(result.detail()) : null);
            calendar.updated(now);
            assetCalendarRepository.save(calendar);
        });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void savePropertyResult(UUID assetId, CalendarSyncStatus status, String message) {
        assetCalendarSyncRepository.findById(assetId).ifPresent(sync -> {
            LocalDateTime now = LocalDateTime.now();
            sync.setSyncStatus(status);
            sync.setSyncStatusDate(now);
            sync.setLastSyncDate(now);
            sync.setLastSyncMessage(message);
            sync.updated(now);
            assetCalendarSyncRepository.save(sync);
        });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseCalendar(UUID calendarId) {
        assetCalendarRepository.moveStatus(calendarId, IN_PROGRESS, CalendarSyncStatus.PENDING, LocalDateTime.now());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseProperty(UUID assetId) {
        LocalDateTime now = LocalDateTime.now();
        assetCalendarSyncRepository.moveStatus(assetId, IN_PROGRESS, CalendarSyncStatus.PENDING, now);
        assetCalendarRepository.moveStatusByAssetId(assetId, IN_PROGRESS, CalendarSyncStatus.PENDING, now);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failCalendar(UUID calendarId, String message) {
        assetCalendarRepository.fail(calendarId, RUNNING, CalendarSyncStatus.FAILED, message, LocalDateTime.now());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failProperty(UUID assetId, String message) {
        LocalDateTime now = LocalDateTime.now();
        assetCalendarSyncRepository.fail(assetId, RUNNING, CalendarSyncStatus.FAILED, message, now);
        assetCalendarRepository.failByAssetId(assetId, RUNNING, CalendarSyncStatus.FAILED, message, now);
    }

    // Data of the sync

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<CalendarToSync> findCalendar(UUID calendarId) {
        return assetCalendarRepository.findById(calendarId).map(calendar -> {
            Asset asset = assetRepository.findById(calendar.getAssetId())
                    .orElseThrow(() -> new EntityNotFoundException("Asset not found"));
            return new CalendarToSync(calendar.getId(), asset.getId(), asset.getHostId(), asset.isActive(),
                    calendar.getUrl(), calendar.getSource());
        });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean userExists(UUID userId) {
        return userRepository.existsById(userId);
    }

    /** Same rule as SubscriptionByAssetHandler of nimuapp-api. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean hasValidSubscription(UUID hostId) {
        Optional<Subscription> active = subscriptionRepository
                .findFirstByUserIdAndStatusOrderByCreatedDateDesc(hostId, SubscriptionStatus.ACTIVE);
        if (active.isPresent()) {
            return !isExpired(active.get());
        }
        return subscriptionRepository
                .findFirstByUserIdAndStatusOrderByCreatedDateDesc(hostId, SubscriptionStatus.TO_BE_CANCELED)
                .filter(subscription -> subscription.getPlan().getCode() != SubscriptionType.FREE)
                .filter(subscription -> !isExpired(subscription))
                .isPresent();
    }

    private boolean isExpired(Subscription subscription) {
        return subscription.getValidThru().plusHours(expirationGraceHours).isBefore(LocalDateTime.now());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<SyncedRental> findRental(UUID assetId, String externalUid) {
        return rentalRepository.findByAssetIdAndExternalUid(assetId, externalUid).map(CalendarOutAdapter::toSynced);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public List<SyncedRental> findRentals(UUID calendarId) {
        return rentalRepository.findByCalendarId(calendarId).stream().map(CalendarOutAdapter::toSynced).toList();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean overlaps(UUID assetId, LocalDate dateFrom, LocalDate dateTo, UUID excludeRentalId) {
        return rentalRepository.existsOverlappingRental(assetId, dateFrom, dateTo, excludeRentalId);
    }

    /** The rental and its spaces are saved together: if a space fails, the rental is not kept either. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createRental(NewRental newRental) {
        LocalDateTime now = LocalDateTime.now();
        Rental rental = Rental.builder()
                .assetId(newRental.assetId())
                .customerId(newRental.customerId())
                .customerName(newRental.customerName())
                .dateFrom(newRental.dateFrom())
                .dateTo(newRental.dateTo())
                .platform(RentalPlatform.WEB)
                .mediaToken(generateToken())
                .calendarId(newRental.calendarId())
                .externalUid(newRental.externalUid())
                .source(newRental.source())
                .status(newRental.status())
                .build();
        rental.created(now);
        Rental saved = rentalRepository.save(rental);

        spaceRepository.findByAssetId(newRental.assetId()).forEach(space -> {
            RentalSpace rentalSpace = RentalSpace.builder()
                    .rentalId(saved.getId())
                    .name(space.getName())
                    .icon(space.getIcon())
                    .type(space.getType())
                    .category(space.getCategory())
                    .timeLimit(space.getTimeLimit())
                    .build();
            rentalSpace.created(now);
            rentalSpaceRepository.save(rentalSpace);
        });
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void linkRental(UUID rentalId, UUID calendarId, CalendarSource source) {
        Rental rental = getRental(rentalId);
        rental.setCalendarId(calendarId);
        rental.setSource(source);
        rental.updated(LocalDateTime.now());
        rentalRepository.save(rental);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateRental(UUID rentalId, LocalDate dateFrom, LocalDate dateTo, RentalStatus status) {
        Rental rental = getRental(rentalId);
        rental.setDateFrom(dateFrom);
        rental.setDateTo(dateTo);
        rental.setStatus(status);
        rental.updated(LocalDateTime.now());
        rentalRepository.save(rental);
    }

    private Rental getRental(UUID rentalId) {
        return rentalRepository.findById(rentalId).orElseThrow(() -> new EntityNotFoundException("Rental not found"));
    }

    private static SyncedRental toSynced(Rental rental) {
        return new SyncedRental(rental.getId(), rental.getCalendarId(), rental.getExternalUid(), rental.getDateFrom(),
                rental.getDateTo(), rental.getStatus());
    }

    /** Same format as SecurityCommon.generateToken of nimuapp-api: 32 random bytes in hex (64 chars). */
    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
