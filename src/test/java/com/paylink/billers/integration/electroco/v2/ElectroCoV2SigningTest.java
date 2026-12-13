package com.paylink.billers.integration.electroco.v2;

import com.paylink.billers.signing.HmacSigner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ElectroCoV2SigningTest {

    @Test
    void shouldSignMethodPathAndBodyTogether() {

        assertEquals("POST\n/v2/payments\n{\"a\":1}",
                ElectroCoV2Signing.canonical("POST", "/v2/payments", "{\"a\":1}"));
        assertEquals("GET\n/v2/bills/1\n", ElectroCoV2Signing.canonical("GET", "/v2/bills/1", null));
    }

    @Test
    void shouldNotLetSignatureOfOneRequestWorkForAnother() {

        HmacSigner signer = new HmacSigner("electroco-secret");
        String forBill = signer.sign(ElectroCoV2Signing.canonical("GET", "/v2/bills/12345678901", ""));

        assertFalse(signer.matches(ElectroCoV2Signing.canonical("GET", "/v2/bills/11111111111", ""), forBill));
    }
}
