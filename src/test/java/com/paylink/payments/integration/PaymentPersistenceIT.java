package com.paylink.payments.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.payments.infrastructure.PaymentRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs against a real PostgreSQL database (integration profile).
 * Checks that the V10 migration and the Payment entities match.
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class PaymentPersistenceIT {

    private static final Long SERVICE_ID = 1L;

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private EntityManager entityManager;

    private Long customerId;
    private Long walletId;

    @BeforeEach
    void setUp() {

        UserAccount customer = accountService.registerCustomer(
                "Payment Integration Customer",
                "01099999981",
                "30301011234581",
                "TestPass123"
        );

        customerId = customer.getId();
        walletId = walletRepository.findByUserId(customerId).orElseThrow().getId();

        flushAndClear();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private Payment newPayment(String reference, String key, String billAmount) {
        return new Payment(
                reference, customerId, null, walletId, SERVICE_ID,
                key, "hash-" + key, "{\"meter\":\"123\"}",
                new BigDecimal(billAmount), new BigDecimal("2.50"));
    }

    @Test
    void shouldSaveAndReloadPaymentWithHistory() {

        Payment payment = newPayment("PL-IT-1", "it-key-1", "350.00");
        payment.holdFunds();
        payment.sendToBiller();
        payment.complete("ELC-777");

        Long id = paymentRepository.save(payment).getId();
        flushAndClear();

        Payment reloaded = paymentRepository.findById(id).orElseThrow();

        assertEquals(PaymentStatus.COMPLETED, reloaded.getStatus());
        assertEquals(new BigDecimal("352.50"), reloaded.getTotalAmount());
        assertEquals("ELC-777", reloaded.getBillerReference());
        assertEquals(4, reloaded.getEvents().size());
        assertEquals(PaymentStatus.COMPLETED, reloaded.getEvents().get(3).getToState());
    }

    @Test
    void shouldFindPaymentByIdempotencyKey() {

        paymentRepository.save(newPayment("PL-IT-2", "it-key-2", "100.00"));
        flushAndClear();

        assertTrue(paymentRepository
                .findByCustomerIdAndIdempotencyKey(customerId, "it-key-2")
                .isPresent());
    }

    @Test
    void shouldRejectSameIdempotencyKeyTwiceForSameCustomer() {

        paymentRepository.save(newPayment("PL-IT-3", "it-key-3", "100.00"));
        flushAndClear();

        // The database refuses the second row (unique customer + key)
        assertThrows(DataIntegrityViolationException.class, () -> {
            paymentRepository.save(newPayment("PL-IT-4", "it-key-3", "100.00"));
            paymentRepository.flush();
        });
    }

    @Test
    void shouldCountOnlyHeldAndCompletedPaymentsTowardDailyLimit() {

        Payment held = newPayment("PL-IT-5", "it-key-5", "1000.00");
        held.holdFunds();

        Payment completed = newPayment("PL-IT-6", "it-key-6", "500.00");
        completed.holdFunds();
        completed.sendToBiller();
        completed.complete("ELC-1");

        Payment rejected = newPayment("PL-IT-7", "it-key-7", "4000.00");
        rejected.reject("Daily limit of 5000.00 EGP would be exceeded");

        paymentRepository.save(held);
        paymentRepository.save(completed);
        paymentRepository.save(rejected);
        flushAndClear();

        BigDecimal spent = paymentRepository.sumSpentSince(
                customerId, LocalDateTime.now().minusDays(1));

        // 1000 + 500; the rejected 4000 and the fees are not counted
        assertEquals(0, new BigDecimal("1500.00").compareTo(spent));
    }

    @Test
    void shouldCountRecentPaymentsForVelocity() {

        paymentRepository.save(newPayment("PL-IT-8", "it-key-8", "50.00"));
        paymentRepository.save(newPayment("PL-IT-9", "it-key-9", "50.00"));
        flushAndClear();

        long recent = paymentRepository.countByCustomerIdAndCreatedAtAfter(
                customerId, LocalDateTime.now().minusSeconds(60));

        assertEquals(2, recent);
    }
}
