package com.paylink.billers.signing;

import javax.crypto.spec.SecretKeySpec;

/**
 * Signs a message with a shared secret (HMAC-SHA256), so the receiver can
 * check it really came from the other side and was not changed on the way.
 * Used for TopUpNet callbacks and for ElectroCo v2 requests.
 */
public class HmacSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private SecretKeySpec key;

    public HmacSigner(String secret) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** The signature of the message, as lower-case hex. */
    public String sign(String message) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** True only when the signature fits the message (compared in constant time). */
    public boolean matches(String message, String signature) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
