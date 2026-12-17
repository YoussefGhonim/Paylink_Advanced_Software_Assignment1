package com.paylink.payments.application.port;

import java.util.Optional;

/**
 * Port: which biller offers a service. Member 3 implements it from the
 * biller catalog (mark the implementation @Primary).
 */
public interface BillerCatalog {

    Optional<String> findBillerCode(Long serviceId);
}
