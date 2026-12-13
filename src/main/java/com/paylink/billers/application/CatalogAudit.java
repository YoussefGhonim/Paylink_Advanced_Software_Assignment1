package com.paylink.billers.application;

/** Writes down who changed the catalog, what and when (Member 1's audit log). */
public interface CatalogAudit {

    void record(Long adminId, String action, String entityType, Long entityId, String oldValue, String newValue);
}
