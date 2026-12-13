package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.integration.HttpLookup;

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
        return HttpLookup.find(http, "ELECTROCO", baseUrl + "/bills/{key}", meterNumber, ElectroCoBillAnswer.class);
    }

    @Override
    public Optional<ElectroCoPayAnswer> findPayment(String reference) {
        return HttpLookup.find(http, "ELECTROCO", baseUrl + "/payments/{key}", reference, ElectroCoPayAnswer.class);
    }
}
