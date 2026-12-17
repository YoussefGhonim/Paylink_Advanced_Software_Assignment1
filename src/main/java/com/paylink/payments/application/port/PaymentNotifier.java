package com.paylink.payments.application.port;

import com.paylink.payments.domain.Payment;

/**
 * Port: tells the customer what happened to a payment (SMS, push, email).
 * Member 4 implements it (mark it @Primary). The payment's status and
 * failure reason say which message to send.
 */
public interface PaymentNotifier {

    void notifyCustomer(Payment payment);
}
