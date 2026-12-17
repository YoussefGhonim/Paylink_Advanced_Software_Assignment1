package com.paylink.billers.integration.electroco.v2;

/**
 * ElectroCo v2 wants every request signed. What is signed: the HTTP
 * method, the path and the body, one per line, so a signature cannot be
 * reused for another request. Sent in the X-ElectroCo-Signature header.
 */
public final class ElectroCoV2Signing {

    public static final String HEADER = "X-ElectroCo-Signature";

    private ElectroCoV2Signing() {
    }

    public static String canonical(String method, String path, String body) {
        return method + "\n" + path + "\n" + (body == null ? "" : body);
    }
}
