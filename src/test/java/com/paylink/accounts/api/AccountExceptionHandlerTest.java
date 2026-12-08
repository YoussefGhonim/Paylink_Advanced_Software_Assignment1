package com.paylink.accounts.api;

import com.paylink.accounts.application.DuplicateAccountException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;

class AccountExceptionHandlerTest {

    private AccountExceptionHandler handler;

    @BeforeEach
    void setUp() {

        handler = new AccountExceptionHandler();
    }

    @Test
    void shouldReturnConflictForDuplicateAccount() {

        ResponseEntity<ApiError> response =
                handler.handleDuplicateAccount(
                        new DuplicateAccountException(
                                "Phone number already registered"));

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(409, response.getBody().status());

        assertEquals(
                "Phone number already registered",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturnBadRequestForInvalidArgument() {

        ResponseEntity<ApiError> response =
                handler.handleInvalidArgument(
                        new IllegalArgumentException(
                                "Invalid amount"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(400, response.getBody().status());
    }

    @Test
    void shouldReturnConflictForInvalidState() {

        ResponseEntity<ApiError> response =
                handler.handleInvalidState(
                        new IllegalStateException(
                                "Funding reference already used"));

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(409, response.getBody().status());
    }

    @Test
    void shouldReturnForbiddenForAccessDenied() {

        ResponseEntity<ApiError> response =
                handler.handleAccessDenied(
                        new AccessDeniedException(
                                "Unauthorized role"));

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(403, response.getBody().status());
    }

    @Test
    void shouldNotExposeInternalArgumentDetails() {

        ResponseEntity<ApiError> response =
                handler.handleInvalidArgument(
                        new IllegalArgumentException(
                                "Internal database information"));

        assertNotNull(response.getBody());

        assertEquals(
                "Invalid request",
                response.getBody().message()
        );
    }

    @Test
    void shouldNotExposeInternalStateDetails() {

        ResponseEntity<ApiError> response =
                handler.handleInvalidState(
                        new IllegalStateException(
                                "Sensitive internal information"));

        assertNotNull(response.getBody());

        assertEquals(
                "Operation cannot be completed in the current state",
                response.getBody().message()
        );
    }
}
