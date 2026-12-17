package com.paylink.notifications.application;

import java.util.Optional;

/** Port: finds the customer's phone number (the data belongs to Member 1's accounts module). */
public interface CustomerContacts {

    Optional<String> phoneOf(Long userId);
}
