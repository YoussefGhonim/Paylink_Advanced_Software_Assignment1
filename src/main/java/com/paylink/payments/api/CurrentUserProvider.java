package com.paylink.payments.api;

import org.springframework.security.core.Authentication;

/**
 * Port: who is calling. Implemented with Member 1's CurrentAccountService.
 */
public interface CurrentUserProvider {

    CurrentUser current(Authentication authentication);
}
