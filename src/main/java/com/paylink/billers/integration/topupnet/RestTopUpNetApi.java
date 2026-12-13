package com.paylink.billers.integration.topupnet;

import com.paylink.billers.integration.BillerTimeoutException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/** Calls TopUpNet's REST/JSON API over HTTP. */
public class RestTopUpNetApi implements TopUpNetApi {

    private final RestClient http;
    private final String baseUrl;

    public RestTopUpNetApi(RestClient http, String baseUrl) {
        this.http = http;
        this.baseUrl = baseUrl;
    }

    @Override
    public TopUpAnswer topUp(TopUpCall call) {

        try {
            return http.post()
                    .uri(baseUrl + "/topups")
                    .body(call)
                    .retrieve()
                    // a rejection (422) still has a JSON answer with the reason
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> { })
                    .body(TopUpAnswer.class);

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("TOPUPNET", e);
        }
    }

    @Override
    public Optional<TopUpAnswer> findTopUp(String reference) {

        try {
            return http.get()
                    .uri(baseUrl + "/topups/{reference}", reference)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                            return Optional.<TopUpAnswer>empty();
                        }

                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new BillerTimeoutException("TOPUPNET", null);
                        }

                        return Optional.ofNullable(response.bodyTo(TopUpAnswer.class));
                    });

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("TOPUPNET", e);
        }
    }
}
