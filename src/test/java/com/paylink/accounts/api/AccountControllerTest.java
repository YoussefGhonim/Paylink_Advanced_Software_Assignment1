package com.paylink.accounts.api;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.DuplicateAccountException;
import com.paylink.accounts.domain.UserAccount;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountControllerTest {

    private AccountService accountService;
    private MockMvc mockMvc;

    private static final String VALID_REQUEST = """
            {
                "fullName": "Test Customer",
                "phone": "01012345678",
                "nationalId": "30301011234567",
                "password": "TestPass123"
            }
            """;

    @BeforeEach
    void setUp() {

        accountService = mock(AccountService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AccountController(accountService))
                .setControllerAdvice(
                        new AccountExceptionHandler())
                .build();
    }

    @Test
    void shouldRegisterCustomerSuccessfully()
            throws Exception {

        UserAccount customer = new UserAccount(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "hashedPassword"
        );

        when(accountService.registerCustomer(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenReturn(customer);

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName")
                        .value("Test Customer"))
                .andExpect(jsonPath("$.role")
                        .value("CUSTOMER"))
                .andExpect(jsonPath("$.verificationLevel")
                        .value("BASIC"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.nationalId")
                        .doesNotHaveJsonPath());

        verify(accountService).registerCustomer(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "TestPass123"
        );
    }

    @Test
    void shouldRejectDuplicateCustomer()
            throws Exception {

        when(accountService.registerCustomer(
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenThrow(
                new DuplicateAccountException(
                        "Phone number already registered")
        );

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Phone number already registered"));
    }

    @Test
    void shouldRejectInvalidPhone()
            throws Exception {

        String request = VALID_REQUEST.replace(
                "01012345678", "123");

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldRejectInvalidNationalId()
            throws Exception {

        String request = VALID_REQUEST.replace(
                "30301011234567", "123");

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldRejectShortPassword()
            throws Exception {

        String request = VALID_REQUEST.replace(
                "TestPass123", "123");

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldRejectEmptyFullName()
            throws Exception {

        String request = VALID_REQUEST.replace(
                "Test Customer", "");

        mockMvc.perform(
                post("/api/accounts/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
}
