package com.paylink.payments.api;

import com.paylink.fees.application.FeeService;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;
import com.paylink.payments.application.PaymentQueryService;
import com.paylink.payments.application.PaymentResult;
import com.paylink.payments.application.PaymentService;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Checks who may pay for whom. The services are real, their ports are mocks.
 */
class PaymentControllerTest {

    private static final Long CUSTOMER = 10L;
    private static final Long CUSTOMER_WALLET = 20L;
    private static final Long SERVICE = 30L;
    private static final Long AGENT = 50L;
    private static final Long AGENT_WALLET = 60L;
    private static final BigDecimal BILL = new BigDecimal("350.00");
    private static final BigDecimal TOTAL = new BigDecimal("352.50");

    private PaymentRepository paymentRepository;
    private WalletOperations walletOperations;
    private CurrentUserProvider currentUserProvider;
    private Authentication authentication;

    private PaymentController controller;

    @BeforeEach
    void setUp() {

        paymentRepository = mock(PaymentRepository.class);
        walletOperations = mock(WalletOperations.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        authentication = mock(Authentication.class);

        BillerCatalog billerCatalog = mock(BillerCatalog.class);
        CustomerDirectory customerDirectory = mock(CustomerDirectory.class);
        BillerGateway billerGateway = mock(BillerGateway.class);
        FeeRuleRepository feeRuleRepository = mock(FeeRuleRepository.class);
        SystemSettingRepository settingRepository = mock(SystemSettingRepository.class);

        when(billerCatalog.findBillerCode(SERVICE)).thenReturn(Optional.of("ELECTROCO"));
        when(feeRuleRepository.findByServiceIdAndActiveTrue(SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(SERVICE, new BigDecimal("2.50"))));
        when(settingRepository.findAll()).thenReturn(List.of(
                new SystemSetting("payment.min_amount", "5.00", "min"),
                new SystemSetting("payment.max_amount", "10000.00", "max"),
                new SystemSetting("limit.daily.basic", "5000.00", "basic"),
                new SystemSetting("limit.daily.verified", "30000.00", "verified"),
                new SystemSetting("velocity.max_payments", "5", "count"),
                new SystemSetting("velocity.window_seconds", "60", "window"),
                new SystemSetting("velocity.suspension_minutes", "10", "suspension"),
                new SystemSetting("commission.agent_rate", "0.40", "rate")));

        when(customerDirectory.find(CUSTOMER))
                .thenReturn(Optional.of(new CustomerInfo(CUSTOMER, CUSTOMER_WALLET, true, false)));
        when(customerDirectory.find(AGENT))
                .thenReturn(Optional.of(new CustomerInfo(AGENT, AGENT_WALLET, true, true)));

        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 0);
        when(paymentRepository.sumSpentSince(CUSTOMER, now.toLocalDate().atStartOfDay()))
                .thenReturn(BigDecimal.ZERO);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(walletOperations.holdFunds(any(), any(), any(), any())).thenReturn(true);
        when(billerGateway.pay(any(BillerPaymentRequest.class))).thenReturn(BillerResult.success("ELC-1"));

        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Clock clock = Clock.fixed(now.atZone(cairo).toInstant(), cairo);
        FeeService feeService = new FeeService(feeRuleRepository, mock(FeePromotionRepository.class));

        PaymentService paymentService = new PaymentService(
                paymentRepository, billerCatalog, customerDirectory, walletOperations,
                billerGateway, mock(PaymentNotifier.class), feeService,
                new SettingsService(settingRepository), clock);

        PaymentQueryService queryService = new PaymentQueryService(
                paymentRepository, billerCatalog, feeService, clock);

        controller = new PaymentController(paymentService, queryService, currentUserProvider);
    }

    private void loggedInAs(Long userId, String role) {
        when(currentUserProvider.current(authentication)).thenReturn(new CurrentUser(userId, role));
    }

    @Test
    void shouldLetCustomerPayForThemselves() {

        loggedInAs(CUSTOMER, "CUSTOMER");

        PaymentResult result = controller.pay(
                "key-1", new PayRequest(SERVICE, BILL, "{}", null), authentication);

        assertEquals(PaymentStatus.COMPLETED, result.status());

        // the customer's own wallet was charged, by the customer
        verify(walletOperations).holdFunds(CUSTOMER_WALLET, null, TOTAL, CUSTOMER);
    }

    @Test
    void shouldNotLetCustomerPayForSomeoneElse() {

        loggedInAs(CUSTOMER, "CUSTOMER");

        assertThrows(AccessDeniedException.class, () -> controller.pay(
                "key-2", new PayRequest(SERVICE, BILL, "{}", 99L), authentication));
    }

    @Test
    void shouldLetAgentPayForNamedCustomer() {

        loggedInAs(AGENT, "AGENT");

        PaymentResult result = controller.pay(
                "key-3", new PayRequest(SERVICE, BILL, "{}", CUSTOMER), authentication);

        assertEquals(PaymentStatus.COMPLETED, result.status());

        // the customer's wallet is charged, the agent is recorded as the actor
        verify(walletOperations).holdFunds(CUSTOMER_WALLET, null, TOTAL, AGENT);
    }

    @Test
    void shouldRequireCustomerWhenAgentPays() {

        loggedInAs(AGENT, "AGENT");

        assertThrows(IllegalArgumentException.class, () -> controller.pay(
                "key-4", new PayRequest(SERVICE, BILL, "{}", null), authentication));
    }

    @Test
    void shouldNotLetOtherRolesPay() {

        loggedInAs(7L, "SUPPORT");

        assertThrows(AccessDeniedException.class, () -> controller.pay(
                "key-5", new PayRequest(SERVICE, BILL, "{}", CUSTOMER), authentication));
    }

    @Test
    void shouldOnlyShowHistoryToCustomers() {

        loggedInAs(AGENT, "AGENT");

        assertThrows(AccessDeniedException.class, () -> controller.history(authentication));
    }
}
