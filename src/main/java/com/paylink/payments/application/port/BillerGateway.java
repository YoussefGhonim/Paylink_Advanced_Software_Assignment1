package com.paylink.payments.application.port;

/**
 * Port: sends a payment to the right biller. Member 3 implements it with
 * the ElectroCo, AquaCo and TopUpNet adapters (mark it @Primary).
 */
public interface BillerGateway {

    BillerResult pay(BillerPaymentRequest request);
}
