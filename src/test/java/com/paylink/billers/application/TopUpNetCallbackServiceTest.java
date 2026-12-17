package com.paylink.billers.application;

import com.paylink.billers.infrastructure.BillerCallbackRepository;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopUpNetCallbackServiceTest {

    private static final Long PAYMENT_ID = 42L;
    private static final String RAW = "{\"reference\":\"PL-1\"}";

    private BillerCallbackRepository callbacks;
    private RecordingPaymentUpdates payments;
    private TopUpNetCallbackService service;

    @BeforeEach
    void setUp() {

        callbacks = mock(BillerCallbackRepository.class);
        payments = new RecordingPaymentUpdates(Map.of("PL-1", PAYMENT_ID));
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneId.of("Africa/Cairo"));

        service = new TopUpNetCallbackService(callbacks, payments, clock);
    }

    @Test
    void shouldCompletePaymentOnSuccessCallback() {

        CallbackOutcome outcome = service.receive(new TopUpNetCallback("PL-1", "TUN-1", "SUCCESS", null), RAW);

        assertEquals(CallbackOutcome.PROCESSED, outcome);
        assertEquals(List.of(BillerResult.success("TUN-1")), payments.answers());
        verify(callbacks).saveAndFlush(any());
    }

    @Test
    void shouldFailPaymentOnFailedCallback() {

        service.receive(new TopUpNetCallback("PL-1", "TUN-1", "FAILED", "Number not active"), RAW);

        assertEquals(BillerOutcome.REFUSED, payments.answers().get(0).outcome());
    }

    @Test
    void shouldIgnoreButLogSecondCallbackOfSamePayment() {

        // hard case #6: TopUpNet sends the same result twice
        when(callbacks.existsByPaymentIdAndDuplicateFalse(PAYMENT_ID)).thenReturn(true);

        CallbackOutcome outcome = service.receive(new TopUpNetCallback("PL-1", "TUN-1", "SUCCESS", null), RAW);

        assertEquals(CallbackOutcome.DUPLICATE, outcome);
        assertEquals(List.of(), payments.answers());
        verify(callbacks).save(any());
        verify(callbacks, never()).saveAndFlush(any());
    }

    @Test
    void shouldRefuseUnknownStatus() {

        assertThrows(InvalidCallbackException.class, () ->
                service.receive(new TopUpNetCallback("PL-1", "TUN-1", "MAYBE", null), RAW));
    }

    @Test
    void shouldRefuseCallbackForUnknownPayment() {

        assertThrows(InvalidCallbackException.class, () ->
                service.receive(new TopUpNetCallback("PL-404", "TUN-1", "SUCCESS", null), RAW));
    }
}
