package com.paylink.billers.application;

import java.util.ArrayList;
import java.util.List;

/** A fake audit log for tests: remembers each action and who did it. */
public class RecordingCatalogAudit implements CatalogAudit {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void record(
            Long adminId, String action, String entityType, Long entityId, String oldValue, String newValue) {
        entries.add(adminId + " " + action + " " + oldValue + " -> " + newValue);
    }

    public List<String> entries() {
        return entries;
    }
}
