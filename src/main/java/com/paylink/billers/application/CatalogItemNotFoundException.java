package com.paylink.billers.application;

/** No biller or service with this code or id. */
public class CatalogItemNotFoundException extends RuntimeException {

    public CatalogItemNotFoundException(String message) {
        super(message);
    }
}
