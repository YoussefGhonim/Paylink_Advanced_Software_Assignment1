package com.paylink.billers.api;

import com.paylink.billers.application.TopUpNetCallbackService;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * The URL TopUpNet calls when a recharge ends (FR-14). No PayLink login
 * here: TopUpNet proves it is TopUpNet by signing the body with the secret
 * both sides share. Unsigned or wrongly signed callbacks are refused.
 */
@RestController
@RequestMapping("/api/callbacks")
public class TopUpNetCallbackController {

    public static final String SIGNATURE_HEADER = "X-TopUpNet-Signature";

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final TopUpNetCallbackService callbackService;
    private final HmacSigner signer;

    public TopUpNetCallbackController(
            TopUpNetCallbackService callbackService,
            @Value("${paylink.billers.topupnet.callback-secret:topupnet-demo-secret}") String secret) {
        this.callbackService = callbackService;
        this.signer = new HmacSigner(secret);
    }

    @PostMapping("/topupnet")
    public ResponseEntity<Map<String, String>> topUpNet(
            @RequestBody String body,
            @RequestHeader(value = SIGNATURE_HEADER, required = false) String signature) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
