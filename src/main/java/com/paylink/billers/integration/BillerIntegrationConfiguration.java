package com.paylink.billers.integration;

import com.paylink.billers.domain.RetrySchedule;
import com.paylink.billers.integration.aquaco.AquaCoApi;
import com.paylink.billers.integration.aquaco.RestAquaCoApi;
import com.paylink.billers.integration.electroco.ElectroCoApi;
import com.paylink.billers.integration.electroco.RestElectroCoApi;
import com.paylink.billers.integration.electroco.v2.RestElectroCoV2Api;
import com.paylink.billers.integration.topupnet.RestTopUpNetApi;
import com.paylink.billers.integration.topupnet.TopUpNetApi;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Arrays;

/**
 * Where the billers live and how long PayLink waits for them. Live billers
 * get 10 seconds (brief); after that the payment becomes Unknown. By
 * default the URLs point at the fake billers inside this application.
 * Scheduling is switched on for the timed biller jobs (callbacks, retries).
 */
@Configuration
@EnableScheduling
public class BillerIntegrationConfiguration {

    @Bean
    RestClient billerRestClient(@Value("${paylink.billers.timeout:PT10S}") Duration timeout) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);

        return RestClient.builder().requestFactory(requestFactory).build();
    }

    /** Retry waits for Unknown payments; the brief says 1, 5 and 15 minutes. */
    @Bean
    RetrySchedule retrySchedule(@Value("${paylink.billers.retry.waits:PT1M,PT5M,PT15M}") String waits) {

        return new RetrySchedule(Arrays.stream(waits.split(","))
                .map(String::trim)
                .map(Duration::parse)
                .toList());
    }

    /**
     * ElectroCo's API version. v2 (the change request: new field names,
     * piasters, signed requests) is the default; v1 can still be chosen.
     * Only this choice changes: the ElectroCo adapter stays the same.
     */
    @Bean
    ElectroCoApi electroCoApi(
            RestClient billerRestClient,
            @Value("${paylink.billers.electroco.url:http://localhost:${server.port:8080}/mock/electroco}") String url,
            @Value("${paylink.billers.electroco.version:v2}") String version,
            @Value("${paylink.billers.electroco.signing-secret:electroco-demo-secret}") String secret) {

        return switch (version) {
            case "v1" -> new RestElectroCoApi(billerRestClient, url);
            case "v2" -> new RestElectroCoV2Api(billerRestClient, url, new HmacSigner(secret));
            default -> throw new IllegalStateException("Unknown ElectroCo API version " + version);
        };
    }

    @Bean
    AquaCoApi aquaCoApi(
            RestClient billerRestClient,
            @Value("${paylink.billers.aquaco.url:http://localhost:${server.port:8080}/mock/aquaco/soap}") String url) {
        return new RestAquaCoApi(billerRestClient, url);
    }

    @Bean
    TopUpNetApi topUpNetApi(
            RestClient billerRestClient,
            @Value("${paylink.billers.topupnet.url:http://localhost:${server.port:8080}/mock/topupnet}") String url) {
        return new RestTopUpNetApi(billerRestClient, url);
    }
}
