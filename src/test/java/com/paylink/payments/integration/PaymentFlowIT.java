package com.paylink.payments.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.WalletBalance;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.billers.integration.BillerAdapter;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeeRuleRepository;
import com.paylink.payments.application.PayCommand;
import com.paylink.payments.application.PaymentResult;
import com.paylink.payments.application.PaymentService;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole payments on a real PostgreSQL database: Member 2's PaymentService
 * with Member 1's real wallet, ledger and settlement (integration profile).
 * Data is really committed (two threads must see it), so every test deletes
 * its own rows afterwards, the same way as Member 1's WalletConcurrencyIT.
 */
@SpringBootTest
@ActiveProfiles("integration")
class PaymentFlowIT {

    private static final Long SERVICE = 9001L;
    private static final String PHONE = "01098888801";
    private static final String NATIONAL_ID = "30301011288801";

    /** What the test biller answers next. */
    private static final AtomicReference<BillerResult> NEXT_ANSWER =
            new AtomicReference<>(BillerResult.success("ELC-IT"));

    /**
     * A test biller adapter for TESTBILLER (the biller of test service 9001,
     * see src/test/resources/db/testdata). The real gateway and adapter
     * factory (Member 3) pick it like any other adapter.
     */
    @TestConfiguration
    static class TestBillers {

        @Bean
        BillerAdapter testBillerAdapter() {

            return new BillerAdapter() {

                @Override
                public String billerCode() {
                    return "TESTBILLER";
                }

                @Override
                public BillerResult pay(BillerPaymentRequest request) {
                    return NEXT_ANSWER.get();
                }
            };
        }
    }

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private FeeRuleRepository feeRuleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long walletId;

    @BeforeEach
    void setUp() {

        // never delete rows anywhere except the test database
        assertEquals("paylink_test",
                jdbcTemplate.queryForObject("SELECT current_database()", String.class));

        cleanUp();

        feeRuleRepository.save(FeeRule.fixed(SERVICE, new BigDecimal("2.50")));

        UserAccount customer = accountService.registerCustomer(
                "Payment Flow Customer", PHONE, NATIONAL_ID, "TestPass123");

        customerId = customer.getId();
        walletId = walletRepository.findByUserId(customerId).orElseThrow().getId();

        NEXT_ANSWER.set(BillerResult.success("ELC-IT"));
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }

    private void topUp(String amount) {
        walletService.topUp(walletId, new BigDecimal(amount), customerId,
                "Payment flow test funding", "FLOW-IT-" + System.nanoTime());
    }

    private PaymentResult pay(String key) {
        return paymentService.pay(new PayCommand(
                customerId, null, SERVICE, key, new BigDecimal("350.00"), "{\"meter\":\"123\"}"));
    }

    private void assertBalance(String available, String held) {

        WalletBalance balance = walletService.getBalance(walletId);

        assertEquals(0, new BigDecimal(available).compareTo(balance.availableBalance()));
        assertEquals(0, new BigDecimal(held).compareTo(balance.heldBalance()));
    }

    @Test
    void shouldCompleteAndChargeBillPlusFee() {

        topUp("1000.00");

        PaymentResult result = pay("flow-1");

        assertEquals(PaymentStatus.COMPLETED, result.status());
        assertBalance("647.50", "0.00");

        // created, funds held, sent to biller, completed
        Long events = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payment_events e JOIN payments p ON p.id = e.payment_id "
                        + "WHERE p.reference = ?", Long.class, result.reference());
        assertEquals(4L, events);
    }

    @Test
    void shouldGiveMoneyBackWhenBillerRefuses() {

        topUp("1000.00");
        NEXT_ANSWER.set(BillerResult.refused("Account closed"));

        PaymentResult result = pay("flow-2");

        assertEquals(PaymentStatus.REFUNDED, result.status());
        assertBalance("1000.00", "0.00");
    }

    @Test
    void shouldKeepMoneyHeldWhenBillerTimesOut() {

        topUp("1000.00");
        NEXT_ANSWER.set(BillerResult.timeout());

        PaymentResult result = pay("flow-3");

        assertEquals(PaymentStatus.UNKNOWN, result.status());
        assertBalance("647.50", "352.50");
    }

    @Test
    void shouldChargeOnceForTheSameRequestSentTwice() {

        topUp("1000.00");

        PaymentResult first = pay("flow-4");
        PaymentResult second = pay("flow-4");

        assertEquals(first.reference(), second.reference());
        assertBalance("647.50", "0.00");
    }

    @Test
    void shouldLetOnlyOneOfTwoSimultaneousPaymentsThrough() throws Exception {

        // enough for one payment of 352.50, not two
        topUp("400.00");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<PaymentResult> one = executor.submit(() -> payWhenStarted("flow-5a", ready, start));
            Future<PaymentResult> two = executor.submit(() -> payWhenStarted("flow-5b", ready, start));

            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();

            List<PaymentStatus> statuses = List.of(
                    one.get(30, TimeUnit.SECONDS).status(),
                    two.get(30, TimeUnit.SECONDS).status());

            assertTrue(statuses.contains(PaymentStatus.COMPLETED));
            assertTrue(statuses.contains(PaymentStatus.REJECTED));

            // never negative: 400.00 - 352.50
            assertBalance("47.50", "0.00");

        } finally {
            executor.shutdownNow();
        }
    }

    private PaymentResult payWhenStarted(String key, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        return pay(key);
    }

    /** Deletes this test's rows in an order the foreign keys allow. */
    private void cleanUp() {

        List<Long> userIds = jdbcTemplate.queryForList(
                "SELECT id FROM users WHERE phone = ?", Long.class, PHONE);

        for (Long userId : userIds) {
            jdbcTemplate.update("DELETE FROM ledger_entries WHERE payment_id IN "
                    + "(SELECT id FROM payments WHERE customer_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM ledger_entries WHERE wallet_id IN "
                    + "(SELECT id FROM wallets WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM wallet_holds WHERE wallet_id IN "
                    + "(SELECT id FROM wallets WHERE user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM payment_events WHERE payment_id IN "
                    + "(SELECT id FROM payments WHERE customer_id = ?)", userId);
            // Member 4: payments now create SMS / push rows (V30), so delete them before the payments
            jdbcTemplate.update("DELETE FROM notifications WHERE payment_id IN "
                    + "(SELECT id FROM payments WHERE customer_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM payments WHERE customer_id = ?", userId);
            jdbcTemplate.update("DELETE FROM wallets WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_id = ? "
                    + "OR (entity_type = 'USER' AND entity_id = ?)", userId, userId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }

        jdbcTemplate.update("DELETE FROM fee_rules WHERE service_id = ?", SERVICE);
    }
}
