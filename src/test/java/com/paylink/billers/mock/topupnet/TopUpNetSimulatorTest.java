package com.paylink.billers.mock.topupnet;

import com.paylink.billers.mock.MockSettings;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopUpNetSimulatorTest {

    private static final String CALLBACK = "http://localhost:8080/api/callbacks/topupnet";

    private MockSettings settings;
    private TopUpNetSimulator topUpNet;

    @BeforeEach
    void setUp() {

        settings = new MockSettings(Duration.ZERO, Duration.ZERO);
        topUpNet = new TopUpNetSimulator(settings);
    }

    @Test
    void shouldOnlyAcceptAtFirst() {

        TopUpStatus answer = topUpNet.accept(recharge("PL-1"));

        assertEquals(TopUpStatus.ACCEPTED, answer.status());
        assertTrue(answer.transactionId().startsWith("TUN-"));
        assertEquals(List.of("PL-1"), topUpNet.waitingReferences());
    }

    @Test
    void shouldRejectWrongPhoneNumberAtOnce() {

        TopUpStatus answer = topUpNet.accept(
                new TopUpRequest("12345", new BigDecimal("50.00"), "PL-2", CALLBACK));

        assertEquals(TopUpStatus.REJECTED, answer.status());
    }

    @Test
    void shouldReportSuccessLaterThroughOneCallback() {

        topUpNet.accept(recharge("PL-3"));

        List<TopUpCallback> callbacks = topUpNet.complete("PL-3");

        assertEquals(1, callbacks.size());
        assertEquals(CALLBACK, callbacks.get(0).callbackUrl());
        assertEquals(TopUpStatus.SUCCESS, callbacks.get(0).result().status());
        assertEquals(TopUpStatus.SUCCESS, topUpNet.findTopUp("PL-3").orElseThrow().status());
    }

    @Test
    void shouldReportFailureWhenTesterSaysSo() {

        settings.setRefuseAll(true);
        topUpNet.accept(recharge("PL-4"));

        assertEquals(TopUpStatus.FAILED, topUpNet.complete("PL-4").get(0).result().status());
    }

    @Test
    void shouldSendSameCallbackTwiceWhenTesterSaysSo() {

        // hard case #6: TopUpNet calls back twice for the same recharge
        settings.setDuplicateCallbacks(true);
        topUpNet.accept(recharge("PL-5"));

        List<TopUpCallback> callbacks = topUpNet.complete("PL-5");

        assertEquals(2, callbacks.size());
        assertEquals(callbacks.get(0), callbacks.get(1));
    }

    @Test
    void shouldFinishRechargeOnlyOnce() {

        topUpNet.accept(recharge("PL-6"));
        topUpNet.complete("PL-6");

        assertEquals(List.of(), topUpNet.complete("PL-6"));
        assertEquals(List.of(), topUpNet.waitingReferences());
    }

    @Test
    void shouldGiveSameAnswerForSameReference() {

        TopUpStatus first = topUpNet.accept(recharge("PL-7"));
        TopUpStatus second = topUpNet.accept(recharge("PL-7"));

        assertEquals(first, second);
    }

    private static TopUpRequest recharge(String reference) {
        return new TopUpRequest("01012345678", new BigDecimal("50.00"), reference, CALLBACK);
    }
}
