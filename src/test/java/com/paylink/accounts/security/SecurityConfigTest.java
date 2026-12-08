package com.paylink.accounts.security;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(SecurityConfigTest.TestConfig.class)
@WebAppConfiguration
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            AccountUserDetailsService.class
    })
    static class TestConfig {

        @Bean
        UserAccountRepository userRepository() {
            return mock(UserAccountRepository.class);
        }

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    @RestController
    static class TestController {

        @GetMapping("/api/health")
        public String health() {
            return "OK";
        }

        @PostMapping("/api/accounts/register")
        public String register() {
            return "Registered";
        }

        @GetMapping("/api/wallet/balance")
        public String balance() {
            return "Balance";
        }

        @PostMapping("/api/accounts/1/verify")
        public String verifyCustomer() {
            return "Verified";
        }

        @PostMapping("/api/accounts/1/block")
        public String blockCustomer() {
            return "Blocked";
        }

        @PostMapping("/api/wallet/top-up/cash")
        public String cashTopUp() {
            return "Cash top-up";
        }

        @GetMapping("/api/internal/test")
        public String internal() {
            return "Internal";
        }
    }

    @BeforeEach
    void setUp() {

        reset(userRepository);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        createAccount("01011111111", Role.CUSTOMER, false);
        createAccount("01022222222", Role.ADMIN, false);
        createAccount("01033333333", Role.SUPPORT, false);
        createAccount("01044444444", Role.AGENT, false);
        createAccount("01055555555", Role.CUSTOMER, true);
    }

    private void createAccount(
            String phone,
            Role role,
            boolean blocked) {

        UserAccount account = mock(UserAccount.class);

        when(account.getPhone()).thenReturn(phone);

        when(account.getPasswordHash()).thenReturn(
                passwordEncoder.encode("TestPass123"));

        when(account.getRole()).thenReturn(role);

        when(account.isBlocked()).thenReturn(blocked);

        when(userRepository.findByPhone(phone))
                .thenReturn(Optional.of(account));
    }

    @Test
    void shouldAllowPublicHealthEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowPublicRegistration()
            throws Exception {

        mockMvc.perform(
                post("/api/accounts/register")
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectUnauthenticatedWalletRequest()
            throws Exception {

        mockMvc.perform(get("/api/wallet/balance"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAuthenticatedCustomer()
            throws Exception {

        mockMvc.perform(
                get("/api/wallet/balance")
                        .with(httpBasic(
                                "01011111111",
                                "TestPass123")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectIncorrectPassword()
            throws Exception {

        mockMvc.perform(
                get("/api/wallet/balance")
                        .with(httpBasic(
                                "01011111111",
                                "WrongPassword")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectBlockedCustomer()
            throws Exception {

        mockMvc.perform(
                get("/api/wallet/balance")
                        .with(httpBasic(
                                "01055555555",
                                "TestPass123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAdminToVerifyCustomer()
            throws Exception {

        mockMvc.perform(
                post("/api/accounts/1/verify")
                        .with(csrf())
                        .with(httpBasic(
                                "01022222222",
                                "TestPass123")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldPreventCustomerFromVerifyingAccounts()
            throws Exception {

        mockMvc.perform(
                post("/api/accounts/1/verify")
                        .with(csrf())
                        .with(httpBasic(
                                "01011111111",
                                "TestPass123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowSupportToBlockCustomer()
            throws Exception {

        mockMvc.perform(
                post("/api/accounts/1/block")
                        .with(csrf())
                        .with(httpBasic(
                                "01033333333",
                                "TestPass123")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowAgentCashTopUp()
            throws Exception {

        mockMvc.perform(
                post("/api/wallet/top-up/cash")
                        .with(csrf())
                        .with(httpBasic(
                                "01044444444",
                                "TestPass123")))
                .andExpect(status().isOk());
    }

    @Test
    void shouldPreventCustomerFromAgentCashTopUp()
            throws Exception {

        mockMvc.perform(
                post("/api/wallet/top-up/cash")
                        .with(csrf())
                        .with(httpBasic(
                                "01011111111",
                                "TestPass123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnspecifiedEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/internal/test")
                        .with(httpBasic(
                                "01022222222",
                                "TestPass123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectPostWithoutCsrfToken()
            throws Exception {

        mockMvc.perform(
                post("/api/accounts/1/verify")
                        .with(httpBasic(
                                "01022222222",
                                "TestPass123")))
                .andExpect(status().isForbidden());
    }
}
