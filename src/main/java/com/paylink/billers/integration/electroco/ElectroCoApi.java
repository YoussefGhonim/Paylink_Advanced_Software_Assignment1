package com.paylink.billers.integration.electroco;

import java.util.Optional;

/**
 * The wire to ElectroCo. The real one sends HTTP (RestElectroCoApi);
 * tests use a fake. Throws BillerTimeoutException when ElectroCo does not
 * answer in time.
 */
public interface ElectroCoApi {

    ElectroCoPayAnswer pay(ElectroCoPayCall call);

    /** The bill of a meter; empty when ElectroCo does not know the meter. */
    Optional<ElectroCoBillAnswer> findBill(String meterNumber);

    /** A payment ElectroCo received, by PayLink's reference; empty when it has no record. */
    Optional<ElectroCoPayAnswer> findPayment(String reference);
}
