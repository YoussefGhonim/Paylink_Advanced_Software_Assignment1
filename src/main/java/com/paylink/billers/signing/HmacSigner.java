package com.paylink.billers.signing;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Signs a message with a shared secret (HMAC-SHA256), so the receiver can
 * check it really came from the other side and was not changed on the way.
 * Used for TopUpNet callbacks and for ElectroCo v2 requests.
 */
public class HmacSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    public HmacSigner(String secret) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Signing secret is required");
        }

        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /** The signature of the message, as lower-case hex. */
    public String sign(String message) {

        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot sign message", e);
        }
    }

    /** True only when the signature fits the message (compared in constant time). */
    public boolean matches(String message, String signature) {

        if (message == null || signature == null) {
            return false;
        }

        return MessageDigest.isEqual(
                sign(message).getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
