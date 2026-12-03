package com.nimuapp.calendar.sync.application.port.output;

import java.util.UUID;
import java.util.function.Supplier;

public interface PropertyLockOutPort {

    /**
     * Runs the work holding the lock of the property, the same one nimuapp-api takes when it creates or edits a
     * rental. While it is held, nobody else can create or change rentals of the property, so the overlap checks
     * of both sides see each other's rentals.
     */
    <T> T runLocked(UUID assetId, Supplier<T> work);
}
