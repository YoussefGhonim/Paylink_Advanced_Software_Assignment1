package com.paylink.billers.domain;

/**
 * Billers and services are never deleted, only disabled (FR-6), so old
 * payments keep pointing at the service they were made for.
 */
public enum CatalogStatus {
    ACTIVE,
    DISABLED
}
