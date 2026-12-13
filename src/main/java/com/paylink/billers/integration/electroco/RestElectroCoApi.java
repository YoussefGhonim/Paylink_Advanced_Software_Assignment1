package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillerTimeoutException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/** Calls ElectroCo's REST/JSON API over HTTP. */
public class RestElectroCoApi implements ElectroCoApi {

    private final RestClient http;
    private final String baseUrl;

    public RestElectroCoApi(RestClient http, String baseUrl) {
        this.http = http;
        this.baseUrl = baseUrl;
    }

    @Override
    public ElectroCoPayAnswer pay(ElectroCoPayCall call) {

        try {
            return http.post()
                    .uri(baseUrl + "/payments")
                    .body(call)
                    .retrieve()
                    // a refusal (422) still has a JSON answer with the error code
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> { })
                    .body(ElectroCoPayAnswer.class);

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("ELECTROCO", e);
        }
    }

    @Override
    public Optional<ElectroCoBillAnswer> findBill(String meterNumber) {

        try {
            return http.get()
                    .uri(baseUrl + "/bills/{meterNumber}", meterNumber)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                            return Optional.empty();
                        }

                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new BillerTimeoutException("ELECTROCO", null);
                        }

                        return Optional.ofNullable(response.bodyTo(ElectroCoBillAnswer.class));
                    });

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("ELECTROCO", e);
        }
    }
}
