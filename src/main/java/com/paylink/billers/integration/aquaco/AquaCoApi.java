package com.paylink.billers.integration.aquaco;

/**
 * The wire to AquaCo: one SOAP-style XML message in, one XML message out.
 * Throws BillerTimeoutException when AquaCo does not answer in time.
 */
public interface AquaCoApi {

    String send(String soapXml);
}
