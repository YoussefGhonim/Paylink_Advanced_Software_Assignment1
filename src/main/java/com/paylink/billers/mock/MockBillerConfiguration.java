package com.paylink.billers.mock;

import com.paylink.billers.mock.aquaco.AquaCoSimulator;
import com.paylink.billers.mock.electroco.ElectroCoSimulator;
import com.paylink.billers.mock.topupnet.CallbackPoster;
import com.paylink.billers.mock.topupnet.TopUpNetCallbackSender;
import com.paylink.billers.mock.topupnet.TopUpNetSimulator;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * Builds the three fake billers with demo bills and their normal speed
 * from the brief: ElectroCo under 1 second, AquaCo 2 to 4 seconds,
 * TopUpNet accepts at once. Switch them off with
 * paylink.mock-billers.enabled=false.
 */
@Configuration
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
public class MockBillerConfiguration {

    @Bean
    MockBillerSettings mockBillerSettings() {

        return new MockBillerSettings(Map.of(
                "ELECTROCO", new MockSettings(Duration.ofMillis(100), Duration.ofMillis(500)),
                "AQUACO", new MockSettings(Duration.ofSeconds(2), Duration.ofSeconds(4)),
                "TOPUPNET", new MockSettings(Duration.ZERO, Duration.ZERO)));
    }

    @Bean
    ElectroCoSimulator electroCoSimulator(MockBillerSettings settings) {

        MockBillBook bills = new MockBillBook(Map.of(
                "12345678901", new BigDecimal("350.00"),
                "11111111111", new BigDecimal("1200.00")));

        return new ElectroCoSimulator(bills, settings.of("ELECTROCO"), Pause.sleeping());
    }

    @Bean
    AquaCoSimulator aquaCoSimulator(MockBillerSettings settings) {

        MockBillBook bills = new MockBillBook(Map.of(
                "12345678", new BigDecimal("180.00"),
                "87654321", new BigDecimal("95.50")));

        return new AquaCoSimulator(bills, settings.of("AQUACO"), Pause.sleeping());
    }

    @Bean
    TopUpNetSimulator topUpNetSimulator(MockBillerSettings settings) {
        return new TopUpNetSimulator(settings.of("TOPUPNET"));
    }

    /** Calls PayLink back for each recharge after the delay (30 seconds unless set otherwise). */
    @Bean
    TopUpNetCallbackSender topUpNetCallbackSender(
            TopUpNetSimulator topUpNet,
            RestClient billerRestClient,
            @Value("${paylink.billers.topupnet.callback-secret:topupnet-demo-secret}") String secret,
            @Value("${paylink.mock-billers.topupnet.callback-delay:PT30S}") Duration delay) {

        CallbackPoster poster = (url, body, signature) -> billerRestClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-TopUpNet-Signature", signature)
                .body(body)
                .retrieve()
                .toBodilessEntity();

        return new TopUpNetCallbackSender(topUpNet, poster, new HmacSigner(secret), delay);
    }
}
