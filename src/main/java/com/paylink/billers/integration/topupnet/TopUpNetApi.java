package com.paylink.billers.integration.topupnet;

import java.util.Optional;

/**
 * The wire to TopUpNet. Throws BillerTimeoutException when TopUpNet does
 * not answer in time.
 */
public interface TopUpNetApi {

    TopUpAnswer topUp(TopUpCall call);

    /** A recharge TopUpNet received, by PayLink's reference; empty when it has no record. */
    Optional<TopUpAnswer> findTopUp(String reference);
}
