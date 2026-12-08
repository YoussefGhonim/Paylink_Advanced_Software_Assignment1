package com.paylink.accounts.api;

public record ApiError(
        int status,
        String message
) {
}
