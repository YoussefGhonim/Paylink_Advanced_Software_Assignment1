package com.paylink.billers.integration;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

/**
 * A GET to a biller that looks up one record (a bill, a payment, a
 * recharge). 404 means "the biller has no such record"; no answer in time
 * or a server error means we do not know (BillerTimeoutException).
 */
public final class HttpLookup {

    private HttpLookup() {
    }

    public static <T> Optional<T> find(RestClient http, String billerCode, String url, String key, Class<T> type) {
        return find(http, billerCode, http.get().uri(url, key), type);
    }

    /** The same lookup for a full URL with extra headers, for example a signature. */
    public static <T> Optional<T> find(
            RestClient http, String billerCode, String url, Map<String, String> headers, Class<T> type) {

        RestClient.RequestHeadersSpec<?> request = http.get().uri(url);
        headers.forEach(request::header);
        return find(http, billerCode, request, type);
    }

    private static <T> Optional<T> find(
            RestClient http, String billerCode, RestClient.RequestHeadersSpec<?> request, Class<T> type) {

        try {
            return request.exchange((sent, response) -> {
                if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                    return Optional.<T>empty();
                }

                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new BillerTimeoutException(billerCode, null);
                }

                return Optional.ofNullable(response.bodyTo(type));
            });

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException(billerCode, e);
        }
    }
}
