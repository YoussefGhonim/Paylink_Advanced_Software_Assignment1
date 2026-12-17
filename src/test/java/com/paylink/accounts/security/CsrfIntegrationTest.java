package com.paylink.accounts.security;

import com.paylink.accounts.api.CsrfController;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import org.springframework.security.web.csrf.CsrfToken;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import static org.springframework.security.test.web.servlet.setup
        .SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

@SpringJUnitConfig(CsrfIntegrationTest.TestConfig.class)
@WebAppConfiguration
class CsrfIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldGenerateCsrfToken() throws Exception {

        mockMvc.perform(get("/api/csrf"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.token").isNotEmpty())

                .andExpect(jsonPath("$.headerName")
                        .value("X-XSRF-TOKEN"))

                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void shouldAcceptPostWithValidTokenAndCookie()
            throws Exception {

        MvcResult result = requestCsrfToken();

        Cookie cookie = result.getResponse()
                .getCookie("XSRF-TOKEN");

        CsrfToken token = extractToken(result);

        assertNotNull(cookie);

        mockMvc.perform(post("/api/accounts/register")
                        .cookie(cookie)
                        .header(
                                token.getHeaderName(),
                                token.getToken()
                        ))

                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectPostWithoutCsrfToken()
            throws Exception {

        mockMvc.perform(post("/api/accounts/register"))

                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectPostWithInvalidCsrfToken()
            throws Exception {

        MvcResult result = requestCsrfToken();

        Cookie cookie = result.getResponse()
                .getCookie("XSRF-TOKEN");

        assertNotNull(cookie);

        mockMvc.perform(post("/api/accounts/register")
                        .cookie(cookie)
                        .header(
                                "X-XSRF-TOKEN",
                                "invalid-token"
                        ))

                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectPostWithTokenButWithoutCookie()
            throws Exception {

        MvcResult result = requestCsrfToken();

        CsrfToken token = extractToken(result);

        mockMvc.perform(post("/api/accounts/register")
                        .header(
                                token.getHeaderName(),
                                token.getToken()
                        ))

                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectPostWithCookieButWithoutToken()
            throws Exception {

        MvcResult result = requestCsrfToken();

        Cookie cookie = result.getResponse()
                .getCookie("XSRF-TOKEN");

        assertNotNull(cookie);

        mockMvc.perform(post("/api/accounts/register")
                        .cookie(cookie))

                .andExpect(status().isForbidden());
    }

    private MvcResult requestCsrfToken() throws Exception {

        return mockMvc.perform(get("/api/csrf"))

                .andExpect(status().isOk())

                .andReturn();
    }

    private CsrfToken extractToken(MvcResult result) {

        CsrfToken token = (CsrfToken) result.getRequest()
                .getAttribute(CsrfToken.class.getName());

        assertNotNull(token);

        return token;
    }

    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            AccountUserDetailsService.class,
            CsrfController.class
    })
    static class TestConfig {

        @Bean
        UserAccountRepository userAccountRepository() {

            return mock(UserAccountRepository.class);
        }

        @Bean
        TestController testController() {

            return new TestController();
        }
    }

    @RestController
    static class TestController {

        @PostMapping("/api/accounts/register")
        public String register() {

            return "Registration accepted";
        }
    }
}
