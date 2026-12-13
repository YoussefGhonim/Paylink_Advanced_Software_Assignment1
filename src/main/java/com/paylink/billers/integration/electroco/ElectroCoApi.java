package com.paylink.billers.integration.electroco;

/**
 * The wire to ElectroCo. The real one sends HTTP (RestElectroCoApi);
 * tests use a fake. Throws BillerTimeoutException when ElectroCo does not
 * answer in time.
 */
public interface ElectroCoApi {

    ElectroCoPayAnswer pay(ElectroCoPayCall call);
}
