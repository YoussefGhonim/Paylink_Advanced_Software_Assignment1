package com.paylink.billers.integration;

import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BillerAdapterFactoryTest {

    private final BillerAdapter electroCo = adapter("ELECTROCO");
    private final BillerAdapter aquaCo = adapter("AQUACO");

    @Test
    void shouldGiveAdapterOfTheBiller() {

        BillerAdapterFactory factory = new BillerAdapterFactory(List.of(electroCo, aquaCo));

        assertSame(aquaCo, factory.adapterFor("AQUACO"));
        assertEquals(Set.of("ELECTROCO", "AQUACO"), factory.billerCodes());
    }

    @Test
    void shouldRefuseBillerWithoutAdapter() {

        BillerAdapterFactory factory = new BillerAdapterFactory(List.of(electroCo));

        assertThrows(UnknownBillerException.class, () -> factory.adapterFor("NETCO"));
    }

    @Test
    void shouldNotAcceptTwoAdaptersForOneBiller() {

        assertThrows(IllegalStateException.class, () ->
                new BillerAdapterFactory(List.of(electroCo, adapter("ELECTROCO"))));
    }

    static BillerAdapter adapter(String code) {

        return new BillerAdapter() {

            @Override
            public String billerCode() {
                return code;
            }

            @Override
            public BillerResult pay(BillerPaymentRequest request) {
                return BillerResult.success(code + "-1");
            }
        };
    }
}
