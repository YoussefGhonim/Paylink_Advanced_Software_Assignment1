package com.paylink.reconciliation.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.payments.infrastructure.PaymentRepository;
import com.paylink.reconciliation.application.ReconciliationReport;
import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementFileView;
import com.paylink.reconciliation.application.SettlementService;
import com.paylink.reconciliation.domain.ReconciliationResult;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs against PostgreSQL (direct event mode): checks V31, the read-only payment queries,
 * and hard case 7 with real tables.
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class ReconciliationPersistenceIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private SettlementService settlementService;

    @Autowired
    private ReconciliationService reconciliationService;

    @Autowired
    private EntityManager entityManager;

    private Long supportId;
    private Long walletId;

    @BeforeEach
    void setUp() {
        UserAccount customer = accountService.registerCustomer(
                "Reconciliation Integration Customer", "01099999961", "30301011234561", "TestPass123");
        supportId = customer.getId();
        walletId = walletRepository.findByUserId(customer.getId()).orElseThrow().getId();
    }

    private Payment savePayment(String reference) {
        Payment payment = new Payment(reference, supportId, null, walletId, 1L,
                "key-" + reference, "hash-" + reference, "{\"meter\":\"123\"}",
                new BigDecimal("350.00"), new BigDecimal("2.50"));
        payment.holdFunds();
        payment.sendToBiller();
        return payment;
    }

    @Test
    void hardCase7_failedPaymentListedAsPaidIsFlaggedInTheReportAndStaysFailed() {
        Payment failed = savePayment("PL-REC-IT-1");
        failed.fail("ElectroCo refused");
        Payment completed = savePayment("PL-REC-IT-2");
        completed.complete("ELC-1");
        Long failedId = paymentRepository.save(failed).getId();
        paymentRepository.save(completed);
        entityManager.flush();
        entityManager.clear();

        SettlementFileView file = settlementService.receive(supportId, "ELECTROCO", LocalDate.now(), true,
                "electroco-it.csv", "reference,amount,status\nPL-REC-IT-1,350.00,PAID\nPL-REC-IT-2,350.00,PAID");
        entityManager.flush();
        entityManager.clear();

        ReconciliationReport report = reconciliationService.report(file.id());
        assertEquals(1L, report.totals().get(ReconciliationResult.MISMATCH));
        assertTrue(report.totals().get(ReconciliationResult.MATCHED) >= 1L);
        assertTrue(report.needsReview() >= 1L);
        assertEquals(PaymentStatus.FAILED, paymentRepository.findById(failedId).orElseThrow().getStatus());
    }

    @Test
    void paymentTheBillerDoesNotListIsMissingInSettlement() {
        Payment completed = savePayment("PL-REC-IT-3");
        completed.complete("ELC-3");
        paymentRepository.save(completed);
        entityManager.flush();
        entityManager.clear();

        SettlementFileView file = settlementService.receive(supportId, "ELECTROCO", LocalDate.now(), true,
                null, "reference,amount,status\n");
        entityManager.flush();

        ReconciliationReport report = reconciliationService.report(file.id());
        assertTrue(report.items().stream().anyMatch(item ->
                item.result() == ReconciliationResult.MISSING_IN_SETTLEMENT));
        assertEquals(1, reconciliationService.filesOf(LocalDate.now()).stream()
                .filter(f -> f.id().equals(file.id())).count());
    }
}
