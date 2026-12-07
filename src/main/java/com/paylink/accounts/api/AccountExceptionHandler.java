package com.paylink.accounts.api;

import com.paylink.accounts.application.DuplicateAccountException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.paylink.accounts.api")
public class AccountExceptionHandler {

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<ApiError> handleDuplicateAccount(
            DuplicateAccountException exception) {

        ApiError error = new ApiError(
                409,
                exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleInvalidArgument(
            IllegalArgumentException exception) {

        ApiError error = new ApiError(
                400,
                "Invalid request"
        );

        return ResponseEntity
                .badRequest()
                .body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationError(
            MethodArgumentNotValidException exception) {

        ApiError error = new ApiError(
                400,
                "Invalid registration or request information"
        );

        return ResponseEntity
                .badRequest()
                .body(error);
    }
}
