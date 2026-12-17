package com.paylink.billers.integration.aquaco;

import com.paylink.billers.integration.BillerTimeoutException;

import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/** Posts SOAP-style XML to AquaCo over HTTP. */
public class RestAquaCoApi implements AquaCoApi {

    private final RestClient http;
    private final String soapUrl;

    public RestAquaCoApi(RestClient http, String soapUrl) {
        this.http = http;
        this.soapUrl = soapUrl;
    }

    @Override
    public String send(String soapXml) {

        try {
            return http.post()
                    .uri(soapUrl)
                    .contentType(MediaType.TEXT_XML)
                    .body(soapXml)
                    .retrieve()
                    .body(String.class);

        } catch (ResourceAccessException e) {
            throw new BillerTimeoutException("AQUACO", e);
        }
    }
}
