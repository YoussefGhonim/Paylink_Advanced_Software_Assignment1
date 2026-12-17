package com.paylink.billers.api;

import com.paylink.accounts.api.ApiError;
import com.paylink.billers.application.BillNotFoundException;
import com.paylink.billers.application.BillerUnavailableException;
import com.paylink.billers.application.CatalogItemNotFoundException;
import com.paylink.billers.application.DuplicateBillerException;
import com.paylink.billers.application.InvalidBillerInputException;
import com.paylink.billers.application.InvalidCallbackException;
import com.paylink.billers.application.ServiceNotAvailableException;
import com.paylink.fees.application.FeeRuleNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns errors from the biller endpoints into clear HTTP answers, in the
 * same ApiError format as the rest of PayLink.
 */
@RestControllerAdvice(basePackageClasses = BillerExceptionHandler.class)
public class BillerExceptionHandler {

    @ExceptionHandler({
        ServiceNotAvailableException.class, BillNotFoundException.class, CatalogItemNotFoundException.class})
    public ResponseEntity<ApiError> handleNotFound(RuntimeException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(DuplicateBillerException.class)
    public ResponseEntity<ApiError> handleDuplicate(DuplicateBillerException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleInvalidValue(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(InvalidBillerInputException.class)
    public ResponseEntity<ApiError> handleInvalidInput(InvalidBillerInputException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(InvalidCallbackException.class)
    public ResponseEntity<ApiError> handleInvalidCallback(InvalidCallbackException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(BillerUnavailableException.class)
    public ResponseEntity<ApiError> handleUnavailable(BillerUnavailableException exception) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(FeeRuleNotFoundException.class)
    public ResponseEntity<ApiError> handleNoFee(FeeRuleNotFoundException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> handleBadRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, "Invalid request body");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), message));
    }
}
