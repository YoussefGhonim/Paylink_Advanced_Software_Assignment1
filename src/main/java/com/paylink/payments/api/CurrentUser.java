package com.paylink.payments.api;

/**
 * The logged-in user, as the payment endpoints need it.
 */
public record CurrentUser(Long userId, String role) {

    public boolean isCustomer() {
        return "CUSTOMER".equals(role);
    }

    public boolean isAgent() {
        return "AGENT".equals(role);
    }
}
