package com.paylink.payments.application;

import com.paylink.fees.application.FeeService;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;
import com.paylink.payments.application.port.BillerCatalog;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.payments.infrastructure.PaymentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentQueryServiceTest {

    private static final Long CUSTOMER = 10L;
    private static final Long SERVICE = 30L;

    private PaymentRepository paymentRepository;
    private PaymentQueryService queryService;

    private Payment payment;

    @BeforeEach
    void setUp() {

        paymentRepository = mock(PaymentRepository.class);
        BillerCatalog billerCatalog = mock(BillerCatalog.class);
        FeeRuleRepository feeRuleRepository = mock(FeeRuleRepository.class);

        when(billerCatalog.findBillerCode(SERVICE)).thenReturn(Optional.of("ELECTROCO"));
        when(feeRuleRepository.findByServiceIdAndActiveTrue(SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(SERVICE, new BigDecimal("2.50"))));

        Clock clock = Clock.fixed(Instant.parse("2026-12-15T08:00:00Z"), ZoneId.of("Africa/Cairo"));

        queryService = new PaymentQueryService(
                paymentRepository,
                billerCatalog,
                new FeeService(feeRuleRepository, mock(FeePromotionRepository.class)),
                clock);

        payment = new Payment("PL-1", CUSTOMER, null, 20L, SERVICE, "key", "hash", "{}",
                new BigDecimal("350.00"), new BigDecimal("2.50"));
        payment.holdFunds();
        payment.sendToBiller();
        payment.complete("ELC-777");

        when(paymentRepository.findByReference("PL-1")).thenReturn(Optional.of(payment));
    }

    @Test
    void shouldQuoteFeeAndTotalWithoutSaving() {

        QuoteResult quote = queryService.quote(SERVICE, new BigDecimal("350.00"));

        assertEquals("ELECTROCO", quote.billerCode());
        assertEquals(new BigDecimal("2.50"), quote.fee());
        assertEquals(new BigDecimal("352.50"), quote.total());
    }

    @Test
    void shouldFailQuoteForUnknownService() {

        assertThrows(UnknownServiceException.class,
                () -> queryService.quote(999L, new BigDecimal("350.00")));
    }

    @Test
    void shouldShowCustomerTheirOwnPayment() {

        PaymentView view = queryService.findForCustomer("PL-1", CUSTOMER);

        assertEquals(PaymentStatus.COMPLETED, view.status());
        assertEquals("ELC-777", view.billerReference());
        assertEquals("Payment completed", view.message());
    }

    @Test
    void shouldHideOtherCustomersPayments() {

        // looks exactly like a payment that does not exist
        assertThrows(PaymentNotFoundException.class,
                () -> queryService.findForCustomer("PL-1", 99L));
    }

    @Test
    void shouldListCustomerHistory() {

        when(paymentRepository.findByCustomerIdOrderByCreatedAtDescIdDesc(CUSTOMER))
                .thenReturn(List.of(payment));

        List<PaymentView> history = queryService.historyForCustomer(CUSTOMER);

        assertEquals(1, history.size());
        assertEquals("PL-1", history.get(0).reference());
    }

    @Test
    void shouldGiveSupportTheFullHistory() {

        PaymentDetails details = queryService.findForSupport("PL-1");

        assertEquals(CUSTOMER, details.customerId());
        // created + funds held + sent + completed
        assertEquals(4, details.history().size());
        assertEquals(PaymentStatus.COMPLETED, details.history().get(3).to());
    }

    @Test
    void shouldFailSupportSearchForUnknownReference() {

        assertThrows(PaymentNotFoundException.class,
                () -> queryService.findForSupport("PL-NOPE"));
    }
}
