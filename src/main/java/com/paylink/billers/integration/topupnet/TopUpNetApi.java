package com.paylink.billers.integration.topupnet;

/**
 * The wire to TopUpNet. Throws BillerTimeoutException when TopUpNet does
 * not answer in time.
 */
public interface TopUpNetApi {

    TopUpAnswer topUp(TopUpCall call);
}
