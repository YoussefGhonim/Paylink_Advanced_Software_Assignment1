package com.paylink.payments.infrastructure;

import com.paylink.payments.application.port.PaymentNotifier;
import com.paylink.payments.domain.Payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Placeholder until Member 4's notifications exist: only writes a log line.
 * Member 4 replaces it with a PaymentNotifier marked @Primary.
 */
@Component
public class LoggingPaymentNotifier implements PaymentNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingPaymentNotifier.class);

    @Override
    public void notifyCustomer(Payment payment) {
        LOG.info("Payment {} is now {}", payment.getReference(), payment.getStatus());
    }
}
