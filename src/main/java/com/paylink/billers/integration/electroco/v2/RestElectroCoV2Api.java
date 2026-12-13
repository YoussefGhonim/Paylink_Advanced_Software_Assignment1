package com.paylink.billers.integration.electroco.v2;

import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.integration.electroco.ElectroCoApi;
import com.paylink.billers.integration.electroco.ElectroCoBillAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayCall;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

/**
 * Talks to ElectroCo v2 over HTTP: v2 field names, piasters, and a
 * signature on every request. It offers the same ElectroCoApi as v1, so
 * switching versions is a setting (paylink.billers.electroco.version).
 */
public class RestElectroCoV2Api implements ElectroCoApi {

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final RestClient http;
    private final String baseUrl;
    private final HmacSigner signer;

    public RestElectroCoV2Api(RestClient http, String baseUrl, HmacSigner signer) {
        this.http = http;
        this.baseUrl = baseUrl;
        this.signer = signer;
    }

    @Override
    public ElectroCoPayAnswer pay(ElectroCoPayCall call) {

        String path = "/v2/payments";
        String body = JSON.writeValueAsString(ElectroCoV2Translator.toV2(call));

        try {
            String answer = http.post()
                    .uri(baseUrl + path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(ElectroCoV2Signing.HEADER, sign("POST", path, body))
                    .body(body)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().is5xxServerError()
                                || response.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()) {
                            throw new BillerTimeoutException("ELECTROCO", null);
                        }
                        return response.bodyTo(String.class);
                    });

            return answer == null ? null : ElectroCoV2Translator.fromV2(JSON.readValue(answer, V2PaymentResult.class));

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("ELECTROCO", e);
        }
    }

    @Override
    public Optional<ElectroCoBillAnswer> findBill(String meterNumber) {

        return get("/v2/bills/" + meterNumber)
                .map(json -> ElectroCoV2Translator.fromV2(JSON.readValue(json, V2Bill.class)));
    }

    @Override
    public Optional<ElectroCoPayAnswer> findPayment(String reference) {

        return get("/v2/payments/" + reference)
                .map(json -> ElectroCoV2Translator.fromV2(JSON.readValue(json, V2PaymentResult.class)));
    }

    /** A signed GET; 404 means ElectroCo has no such record. */
    private Optional<String> get(String path) {

        try {
            return http.get()
                    .uri(baseUrl + path)
                    .header(ElectroCoV2Signing.HEADER, sign("GET", path, ""))
                    .exchange((request, response) -> {
                        if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                            return Optional.<String>empty();
                        }

                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new BillerTimeoutException("ELECTROCO", null);
                        }

                        return Optional.ofNullable(response.bodyTo(String.class));
                    });

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("ELECTROCO", e);
        }
    }

    private String sign(String method, String path, String body) {
        return signer.sign(ElectroCoV2Signing.canonical(method, path, body));
    }
}
