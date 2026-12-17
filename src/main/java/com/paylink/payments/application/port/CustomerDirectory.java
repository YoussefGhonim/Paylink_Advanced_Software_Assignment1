package com.paylink.payments.application.port;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Port: customer data from the accounts module (Member 1).
 */
public interface CustomerDirectory {

    Optional<CustomerInfo> find(Long userId);

    /** Temporary suspension after a velocity breach (FR-19). */
    void suspend(Long customerId, LocalDateTime until, String reason);
}
