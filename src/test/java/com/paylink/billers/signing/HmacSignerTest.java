package com.paylink.billers.signing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HmacSignerTest {

    private static final String BODY = "{\"reference\":\"PL-1\",\"status\":\"SUCCESS\"}";

    private final HmacSigner signer = new HmacSigner("shared-secret");

    @Test
    void shouldAcceptMessageSignedWithSameSecret() {

        assertTrue(signer.matches(BODY, signer.sign(BODY)));
    }

    @Test
    void shouldRefuseChangedMessage() {

        String signature = signer.sign(BODY);

        assertFalse(signer.matches(BODY.replace("SUCCESS", "FAILED"), signature));
    }

    @Test
    void shouldRefuseSignatureMadeWithAnotherSecret() {

        String forged = new HmacSigner("guessed-secret").sign(BODY);

        assertFalse(signer.matches(BODY, forged));
        assertFalse(signer.matches(BODY, null));
    }

    @Test
    void shouldRequireSecret() {

        assertThrows(IllegalArgumentException.class, () -> new HmacSigner(" "));
    }
}
