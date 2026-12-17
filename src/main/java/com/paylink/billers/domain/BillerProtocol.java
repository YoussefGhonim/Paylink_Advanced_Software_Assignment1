package com.paylink.billers.domain;

/**
 * How PayLink talks to a biller. Each protocol needs its own adapter
 * (FR-15): ElectroCo is REST/JSON, AquaCo is SOAP-style XML, TopUpNet
 * answers later through a callback, NetCo sends a daily CSV file.
 */
public enum BillerProtocol {
    REST_JSON,
    SOAP_XML,
    ASYNC_CALLBACK,
    BATCH_CSV
}
