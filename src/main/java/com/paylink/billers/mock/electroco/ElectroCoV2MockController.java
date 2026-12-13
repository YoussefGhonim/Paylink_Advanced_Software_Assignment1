package com.paylink.billers.mock.electroco;

import com.paylink.billers.integration.electroco.v2.ElectroCoV2Signing;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * The fake ElectroCo after its v2 change: new field names, amounts in
 * piasters, and every request must carry a valid signature. Same company,
 * same bills: it uses the same ElectroCoSimulator as v1.
 */
@RestController
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/mock/electroco/v2")
public class ElectroCoV2MockController {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final ElectroCoSimulator electroCo;
    private final HmacSigner signer;

    public ElectroCoV2MockController(
            ElectroCoSimulator electroCo,
            @Value("${paylink.billers.electroco.signing-secret:electroco-demo-secret}") String secret) {
        this.electroCo = electroCo;
        this.signer = new HmacSigner(secret);
    }

    @GetMapping("/bills/{meterId}")
    public ResponseEntity<Map<String, Object>> bill(
            @PathVariable String meterId,
            @RequestHeader(value = ElectroCoV2Signing.HEADER, required = false) String signature) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @PostMapping("/payments")
    public ResponseEntity<Map<String, Object>> pay(
            @RequestBody String body,
            @RequestHeader(value = ElectroCoV2Signing.HEADER, required = false) String signature) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @GetMapping("/payments/{clientReference}")
    public ResponseEntity<Map<String, Object>> payment(
            @PathVariable String clientReference,
            @RequestHeader(value = ElectroCoV2Signing.HEADER, required = false) String signature) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
