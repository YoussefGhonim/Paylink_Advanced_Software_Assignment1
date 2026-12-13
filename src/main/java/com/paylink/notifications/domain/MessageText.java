package com.paylink.notifications.domain;

/** A ready message: which template was used and the final text. */
public record MessageText(String templateCode, String text) {
}
