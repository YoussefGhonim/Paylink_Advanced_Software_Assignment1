package com.paylink.payments.application;

import com.paylink.fees.application.FeeService;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;
import com.paylink.payments.application.port.BillerCatalog;
import com.paylink.payments.application.port.BillerGateway;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.application.port.CustomerDirectory;
import com.paylink.payments.application.port.CustomerInfo;
import com.paylink.payments.application.port.PaymentNotifier;
import com.paylink.payments.application.port.WalletOperations;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.payments.infrastructure.PaymentRepository;
import com.paylink.settings.application.SettingsService;
import com.paylink.settings.domain.SystemSetting;
import com.paylink.settings.infrastructure.SystemSettingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentServiceTest {

    // ---------- the fake world every test starts from ----------

    private static final Long CUSTOMER = 10L;
    private static final Long CUSTOMER_WALLET = 20L;
    private static final Long SERVICE = 30L;
    private static final Long AGENT = 50L;
    private static final Long AGENT_WALLET = 60L;

    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    // Time is frozen at 10:00 on 15 December 2026
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final LocalDateTime START_OF_TODAY = LocalDateTime.of(2026, 12, 15, 0, 0);
    private static final LocalDateTime ONE_MINUTE_AGO = NOW.minusSeconds(60);

    private static final BigDecimal BILL = new BigDecimal("350.00");
    private static final BigDecimal FEE = new BigDecimal("2.50");
    private static final BigDecimal TOTAL = new BigDecimal("352.50");
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.40");

    private PaymentRepository paymentRepository;
    private BillerCatalog billerCatalog;
    private CustomerDirectory customerDirectory;
    private WalletOperations walletOperations;
    private BillerGateway billerGateway;
    private PaymentNotifier notifier;

    private PaymentService paymentService;

    private Payment lastSaved;

    @BeforeEach
    void setUp() {

        paymentRepository = mock(PaymentRepository.class);
        billerCatalog = mock(BillerCatalog.class);
        customerDirectory = mock(CustomerDirectory.class);
        walletOperations = mock(WalletOperations.class);
        billerGateway = mock(BillerGateway.class);
        notifier = mock(PaymentNotifier.class);

        FeeRuleRepository feeRuleRepository = mock(FeeRuleRepository.class);
        FeePromotionRepository promotionRepository = mock(FeePromotionRepository.class);
        SystemSettingRepository settingRepository = mock(SystemSettingRepository.class);

        // Electricity service: biller ElectroCo, fixed fee 2.50
        when(billerCatalog.findBillerCode(SERVICE)).thenReturn(Optional.of("ELECTROCO"));
        when(feeRuleRepository.findByServiceIdAndActiveTrue(SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(SERVICE, FEE)));

        // The brief's limits
        when(settingRepository.findAll()).thenReturn(List.of(
                new SystemSetting("payment.min_amount", "5.00", "min"),
                new SystemSetting("payment.max_amount", "10000.00", "max"),
                new SystemSetting("limit.daily.basic", "5000.00", "basic"),
                new SystemSetting("limit.daily.verified", "30000.00", "verified"),
                new SystemSetting("velocity.max_payments", "5", "count"),
                new SystemSetting("velocity.window_seconds", "60", "window"),
                new SystemSetting("velocity.suspension_minutes", "10", "suspension"),
                new SystemSetting("commission.agent_rate", "0.40", "rate")));

        // A basic customer who may pay, with enough money, no payments yet today
        when(customerDirectory.find(CUSTOMER))
                .thenReturn(Optional.of(new CustomerInfo(CUSTOMER, CUSTOMER_WALLET, true, false)));
        when(paymentRepository.sumSpentSince(CUSTOMER, START_OF_TODAY)).thenReturn(BigDecimal.ZERO);
        when(paymentRepository.countByCustomerIdAndCreatedAtAfter(CUSTOMER, ONE_MINUTE_AGO)).thenReturn(0L);
        when(walletOperations.holdFunds(CUSTOMER_WALLET, null, TOTAL, CUSTOMER)).thenReturn(true);

        // The fake database gives back whatever is saved, and we keep the last one
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            lastSaved = invocation.getArgument(0);
            return lastSaved;
        });

        Clock clock = Clock.fixed(NOW.atZone(CAIRO).toInstant(), CAIRO);

        paymentService = new PaymentService(
                paymentRepository,
                billerCatalog,
                customerDirectory,
                walletOperations,
                billerGateway,
                notifier,
                new FeeService(feeRuleRepository, promotionRepository),
                new SettingsService(settingRepository),
                clock);
    }

    private PayCommand payElectricity(String key) {
        return new PayCommand(CUSTOMER, null, SERVICE, key, BILL, "{\"meter\":\"123\"}");
    }

    private void billerAnswers(BillerResult result) {
        when(billerGateway.pay(any(BillerPaymentRequest.class))).thenReturn(result);
    }

    // ---------- happy path ----------

    @Test
    void shouldCompletePaymentAndSettleWhenBillerConfirms() {

        billerAnswers(BillerResult.success("ELC-777"));

        PaymentResult result = paymentService.pay(payElectricity("key-1"));

        assertEquals(PaymentStatus.COMPLETED, result.status());
        assertEquals(FEE, result.feeAmount());
        assertEquals(TOTAL, result.totalAmount());

        verify(walletOperations).holdFunds(CUSTOMER_WALLET, null, TOTAL, CUSTOMER);
        verify(walletOperations).settle(null, CUSTOMER_WALLET, null, BILL, FEE, COMMISSION_RATE, CUSTOMER);
        verify(notifier).notifyCustomer(any(Payment.class));
    }

    // ---------- hard case 1: the same request twice ----------

    @Test
    void shouldReturnFirstResultWhenSameRequestArrivesTwice() {

        billerAnswers(BillerResult.success("ELC-777"));

        PaymentResult first = paymentService.pay(payElectricity("key-1"));

        // The second request finds the payment saved by the first one
        when(paymentRepository.findByCustomerIdAndIdempotencyKey(CUSTOMER, "key-1"))
                .thenReturn(Optional.of(lastSaved));

        PaymentResult second = paymentService.pay(payElectricity("key-1"));

        assertEquals(first.reference(), second.reference());
        assertEquals(PaymentStatus.COMPLETED, second.status());

        // one charge, one biller call
        verify(billerGateway, times(1)).pay(any(BillerPaymentRequest.class));
        verify(walletOperations, times(1)).holdFunds(CUSTOMER_WALLET, null, TOTAL, CUSTOMER);
    }

    @Test
    void shouldRefuseSameKeyWithDifferentPaymentData() {

        billerAnswers(BillerResult.success("ELC-777"));
        paymentService.pay(payElectricity("key-1"));

        when(paymentRepository.findByCustomerIdAndIdempotencyKey(CUSTOMER, "key-1"))
                .thenReturn(Optional.of(lastSaved));

        PayCommand differentAmount = new PayCommand(
                CUSTOMER, null, SERVICE, "key-1", new BigDecimal("999.00"), "{\"meter\":\"123\"}");

        assertThrows(IdempotencyConflictException.class,
                () -> paymentService.pay(differentAmount));
    }

    // ---------- fraud checks (cycle 3) ----------

    @Test
    void shouldRejectWithoutTouchingMoneyWhenDailyLimitIsExceeded() {

        when(paymentRepository.sumSpentSince(CUSTOMER, START_OF_TODAY))
                .thenReturn(new BigDecimal("4900.00"));

        PaymentResult result = paymentService.pay(payElectricity("key-2"));

        assertEquals(PaymentStatus.REJECTED, result.status());
        assertTrue(result.message().contains("Daily limit"));

        verify(walletOperations, never()).holdFunds(any(), any(), any(), any());
        verify(billerGateway, never()).pay(any(BillerPaymentRequest.class));
    }

    @Test
    void shouldRejectPaymentFromBlockedAccount() {

        when(customerDirectory.find(CUSTOMER))
                .thenReturn(Optional.of(new CustomerInfo(CUSTOMER, CUSTOMER_WALLET, false, false)));

        PaymentResult result = paymentService.pay(payElectricity("key-3"));

        assertEquals(PaymentStatus.REJECTED, result.status());
        assertTrue(result.message().contains("blocked"));
    }

    @Test
    void shouldSuspendAccountForTenMinutesOnVelocityBreach() {

        when(paymentRepository.countByCustomerIdAndCreatedAtAfter(CUSTOMER, ONE_MINUTE_AGO))
                .thenReturn(5L);

        PaymentResult result = paymentService.pay(payElectricity("key-4"));

        assertEquals(PaymentStatus.REJECTED, result.status());

        verify(customerDirectory).suspend(
                CUSTOMER,
                NOW.plusMinutes(10),
                "Too many payments: more than 5 in 60 seconds. Account suspended for 10 minutes");
    }

    // ---------- hard case 4: not enough money ----------

    @Test
    void shouldRejectWhenBalanceIsTooLow() {

        when(walletOperations.holdFunds(CUSTOMER_WALLET, null, TOTAL, CUSTOMER)).thenReturn(false);

        PaymentResult result = paymentService.pay(payElectricity("key-5"));

        assertEquals(PaymentStatus.REJECTED, result.status());
        assertEquals("Insufficient balance", result.message());

        verify(billerGateway, never()).pay(any(BillerPaymentRequest.class));
    }

    // ---------- hard case 3: the biller refuses ----------

    @Test
    void shouldFailReleaseHoldAndNotifyWhenBillerRefuses() {

        billerAnswers(BillerResult.refused("Account closed"));

        PaymentResult result = paymentService.pay(payElectricity("key-6"));

        // Failed, then the hold is released (Refunded)
        assertEquals(PaymentStatus.REFUNDED, result.status());
        assertEquals("Account closed", result.message());

        verify(walletOperations).releaseFunds(CUSTOMER_WALLET, null, CUSTOMER);
        verify(walletOperations, never()).settle(any(), any(), any(), any(), any(), any(), any());
        verify(notifier).notifyCustomer(any(Payment.class));
    }

    // ---------- hard case 2: the biller is too slow ----------

    @Test
    void shouldBecomeUnknownAndKeepMoneyHeldOnTimeout() {

        billerAnswers(BillerResult.timeout());

        PaymentResult result = paymentService.pay(payElectricity("key-7"));

        assertEquals(PaymentStatus.UNKNOWN, result.status());
        assertEquals("Your payment is being processed", result.message());

        // money stays held: no release, no settlement
        verify(walletOperations, never()).releaseFunds(any(), any(), any());
        verify(walletOperations, never()).settle(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldTreatBillerErrorAsUnknown() {

        when(billerGateway.pay(any(BillerPaymentRequest.class)))
                .thenThrow(new IllegalStateException("Connection reset"));

        PaymentResult result = paymentService.pay(payElectricity("key-8"));

        assertEquals(PaymentStatus.UNKNOWN, result.status());
        verify(walletOperations, never()).releaseFunds(any(), any(), any());
    }

    // ---------- TopUpNet: answer comes later in a callback ----------

    @Test
    void shouldWaitForCallbackWhenBillerAcceptsForLater() {

        billerAnswers(BillerResult.pending());

        PaymentResult result = paymentService.pay(payElectricity("key-9"));

        assertEquals(PaymentStatus.SENT_TO_BILLER, result.status());
    }

    @Test
    void shouldCompleteWaitingPaymentWhenCallbackConfirms() {

        billerAnswers(BillerResult.pending());
        PaymentResult pending = paymentService.pay(payElectricity("key-10"));

        when(paymentRepository.findByReference(pending.reference()))
                .thenReturn(Optional.of(lastSaved));

        PaymentResult result = paymentService.handleBillerResult(
                pending.reference(), BillerResult.success("TOP-55"));

        assertEquals(PaymentStatus.COMPLETED, result.status());
        verify(walletOperations).settle(null, CUSTOMER_WALLET, null, BILL, FEE, COMMISSION_RATE, CUSTOMER);
    }

    // ---------- hard case 6: the success callback arrives twice ----------

    @Test
    void shouldIgnoreDuplicateSuccessCallback() {

        billerAnswers(BillerResult.pending());
        PaymentResult pending = paymentService.pay(payElectricity("key-11"));

        when(paymentRepository.findByReference(pending.reference()))
                .thenReturn(Optional.of(lastSaved));

        paymentService.handleBillerResult(pending.reference(), BillerResult.success("TOP-55"));
        PaymentResult again = paymentService.handleBillerResult(
                pending.reference(), BillerResult.success("TOP-55"));

        assertEquals(PaymentStatus.COMPLETED, again.status());

        // settled exactly once
        verify(walletOperations, times(1))
                .settle(null, CUSTOMER_WALLET, null, BILL, FEE, COMMISSION_RATE, CUSTOMER);
    }

    @Test
    void shouldChangeNothingWhenStillPendingAnswerArrives() {

        billerAnswers(BillerResult.pending());
        PaymentResult pending = paymentService.pay(payElectricity("key-15"));

        when(paymentRepository.findByReference(pending.reference()))
                .thenReturn(Optional.of(lastSaved));

        PaymentResult result = paymentService.handleBillerResult(
                pending.reference(), BillerResult.pending());

        assertEquals(PaymentStatus.SENT_TO_BILLER, result.status());

        // the customer was told once (by pay), not again
        verify(notifier, times(1)).notifyCustomer(any(Payment.class));
    }

    @Test
    void shouldFailClearlyForUnknownPaymentReference() {

        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.handleBillerResult("PL-NOPE", BillerResult.success("X")));
    }

    // ---------- agent payments (FR-17) ----------

    @Test
    void shouldPayAgentCommissionForAgentAssistedPayment() {

        when(customerDirectory.find(AGENT))
                .thenReturn(Optional.of(new CustomerInfo(AGENT, AGENT_WALLET, true, true)));
        when(walletOperations.holdFunds(CUSTOMER_WALLET, null, TOTAL, AGENT)).thenReturn(true);
        billerAnswers(BillerResult.success("ELC-778"));

        PayCommand byAgent = new PayCommand(
                CUSTOMER, AGENT, SERVICE, "key-12", BILL, "{\"meter\":\"123\"}");

        PaymentResult result = paymentService.pay(byAgent);

        assertEquals(PaymentStatus.COMPLETED, result.status());
        verify(walletOperations).settle(null, CUSTOMER_WALLET, AGENT_WALLET, BILL, FEE, COMMISSION_RATE, AGENT);
    }

    // ---------- hard case 5 (our side): notifications must not break payments ----------

    @Test
    void shouldStillCompleteWhenNotificationFails() {

        billerAnswers(BillerResult.success("ELC-777"));
        doThrow(new IllegalStateException("SMS provider down"))
                .when(notifier).notifyCustomer(any(Payment.class));

        PaymentResult result = paymentService.pay(payElectricity("key-13"));

        assertEquals(PaymentStatus.COMPLETED, result.status());
    }

    // ---------- bad input ----------

    @Test
    void shouldFailClearlyForUnknownService() {

        PayCommand unknownService = new PayCommand(
                CUSTOMER, null, 999L, "key-14", BILL, "{}");

        assertThrows(UnknownServiceException.class,
                () -> paymentService.pay(unknownService));
    }
}
