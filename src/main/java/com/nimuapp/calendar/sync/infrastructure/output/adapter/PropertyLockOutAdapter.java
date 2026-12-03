package com.nimuapp.calendar.sync.infrastructure.output.adapter;

import com.nimuapp.calendar.sync.application.port.output.PropertyLockOutPort;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Lock of a property with a PostgreSQL transaction advisory lock: it is released when the transaction ends, also
 * if the instance stops. nimuapp-api builds the same key from the asset id (AssetLockRepository), so both sides
 * wait for each other. The work inside runs in its own transactions (REQUIRES_NEW), this one only holds the lock.
 */
@Component
@RequiredArgsConstructor
public class PropertyLockOutAdapter implements PropertyLockOutPort {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public <T> T runLocked(UUID assetId, Supplier<T> work) {
        entityManager.createNativeQuery("SELECT 1 FROM pg_advisory_xact_lock(:key)")
                .setParameter("key", key(assetId))
                .getSingleResult();
        return work.get();
    }

    /** Same key as nimuapp-api. */
    static long key(UUID assetId) {
        return assetId.getMostSignificantBits() ^ assetId.getLeastSignificantBits();
    }
}
