package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.RetrySchedule;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;
import com.paylink.billers.integration.BillerAdapter;
import com.paylink.billers.integration.BillerAdapterFactory;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentRetryServiceTest {

    private static final Long ELECTRICITY = 1L;
    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final LocalDateTime NOW_LOCAL = LocalDateTime.ofInstant(NOW, CAIRO);

    private FakeUnknownPayments unknownPayments;
    private RecordingPaymentUpdates payments;
    private BillerResult electroCoAnswer;
    private PaymentRetryService retryService;

    @BeforeEach
    void setUp() {

        Biller electroCo = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);
        BillerService electricity = electroCo.addService(
                "Home electricity bill", new BigDecimal("5.00"), new BigDecimal("10000.00"));

        BillerServiceRepository serviceRepository = mock(BillerServiceRepository.class);
        when(serviceRepository.findById(ELECTRICITY)).thenReturn(Optional.of(electricity));
        CatalogService catalog = new CatalogService(mock(BillerRepository.class), serviceRepository);

        unknownPayments = new FakeUnknownPayments();
        payments = new RecordingPaymentUpdates(Map.of());

        retryService = new PaymentRetryService(
                unknownPayments,
                catalog,
                new BillerAdapterFactory(List.of(electroCoAdapter())),
                payments,
                RetrySchedule.BRIEF,
                Clock.fixed(NOW, CAIRO));
    }

    @Test
    void shouldCompletePaymentWhenElectroCoSaysItWasPaid() {

        // hard case #2: the late payment did go through at ElectroCo
        unknownPayments.due.add(new UnknownPayment(7L, "PL-7", ELECTRICITY, 0, 3L));
        electroCoAnswer = BillerResult.success("ELC-1");

        assertEquals(1, retryService.retryDuePayments());
        assertEquals(List.of(BillerResult.success("ELC-1")), payments.answers());
        assertEquals(1, unknownPayments.attempts.get(0));
        assertNull(unknownPayments.nextRetries.get(0));
    }

    @Test
    void shouldFailPaymentWhenElectroCoNeverGotIt() {

        unknownPayments.due.add(new UnknownPayment(7L, "PL-7", ELECTRICITY, 0, 3L));
        electroCoAnswer = BillerResult.refused("ElectroCo has no record of this payment");

        retryService.retryDuePayments();

        assertEquals(List.of(electroCoAnswer), payments.answers());
    }

    @Test
    void shouldAskAgainFiveMinutesLaterWhenStillNoAnswer() {

        unknownPayments.due.add(new UnknownPayment(7L, "PL-7", ELECTRICITY, 0, 3L));
        electroCoAnswer = BillerResult.timeout();

        assertEquals(0, retryService.retryDuePayments());
        assertEquals(List.of(), payments.answers());
        assertEquals(NOW_LOCAL.plusMinutes(5), unknownPayments.nextRetries.get(0));
    }

    @Test
    void shouldLeavePaymentForReconciliationAfterThirdQuestion() {

        unknownPayments.due.add(new UnknownPayment(7L, "PL-7", ELECTRICITY, 2, 5L));
        electroCoAnswer = BillerResult.timeout();

        retryService.retryDuePayments();

        assertEquals(3, unknownPayments.attempts.get(0));
        assertNull(unknownPayments.nextRetries.get(0));
        assertEquals(List.of(), payments.answers());
    }

    @Test
    void shouldLookOnlyForPaymentsUnknownForAtLeastOneMinute() {

        retryService.retryDuePayments();

        assertEquals(NOW_LOCAL.minusMinutes(1), unknownPayments.askedFirstDueBefore);
        assertEquals(3, unknownPayments.askedMaxAttempts);
    }

    @Test
    void shouldLeavePaymentAloneWhenSomeoneElseChangedIt() {

        // for example a callback finished it while PayLink was asking
        unknownPayments.due.add(new UnknownPayment(7L, "PL-7", ELECTRICITY, 0, 3L));
        unknownPayments.changedMeanwhile = true;
        electroCoAnswer = BillerResult.success("ELC-1");

        assertEquals(0, retryService.retryDuePayments());
        assertEquals(List.of(), payments.answers());
    }

    private BillerAdapter electroCoAdapter() {

        return new BillerAdapter() {

            @Override
            public String billerCode() {
                return "ELECTROCO";
            }

            @Override
            public BillerResult pay(BillerPaymentRequest request) {
                throw new AssertionError("A retry must never pay again");
            }

            @Override
            public BillerResult checkStatus(String paymentReference) {
                return electroCoAnswer;
            }
        };
    }

    /** In-memory Unknown payments that remember what the service wrote. */
    private static final class FakeUnknownPayments implements UnknownPayments {

        private final List<UnknownPayment> due = new ArrayList<>();
        private final List<Integer> attempts = new ArrayList<>();
        private final List<LocalDateTime> nextRetries = new ArrayList<>();
        private LocalDateTime askedFirstDueBefore;
        private int askedMaxAttempts;
        private boolean changedMeanwhile;

        @Override
        public List<UnknownPayment> dueForRetry(LocalDateTime now, LocalDateTime firstDueBefore, int maxAttempts) {
            askedFirstDueBefore = firstDueBefore;
            askedMaxAttempts = maxAttempts;
            return due;
        }

        @Override
        public boolean recordAttempt(UnknownPayment payment, int attemptCount, LocalDateTime nextRetryAt) {

            if (changedMeanwhile) {
                return false;
            }

            attempts.add(attemptCount);
            nextRetries.add(nextRetryAt);
            return true;
        }
    }
}
