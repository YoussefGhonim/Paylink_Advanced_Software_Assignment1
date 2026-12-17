package com.paylink.billers.mock.electroco;

import com.paylink.billers.integration.electroco.v2.ElectroCoV2Signing;
import com.paylink.billers.signing.HmacSigner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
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

        if (!signedCorrectly("GET", "/v2/bills/" + meterId, "", signature)) {
            return unsigned();
        }

        return electroCo.findBill(meterId)
                .map(bill -> ResponseEntity.ok(Map.<String, Object>of(
                        "meterId", bill.meterNumber(),
                        "duePiasters", bill.amountDue().movePointRight(2).longValueExact(),
                        "currency", bill.currency())))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/payments")
    public ResponseEntity<Map<String, Object>> pay(
            @RequestBody String body,
            @RequestHeader(value = ElectroCoV2Signing.HEADER, required = false) String signature) {

        if (!signedCorrectly("POST", "/v2/payments", body, signature)) {
            return unsigned();
        }

        ElectroCoPaymentRequest request;
        try {
            Map<String, Object> fields = JSON.readValue(body, new TypeReference<Map<String, Object>>() { });
            BigDecimal pounds = BigDecimal.valueOf(((Number) fields.get("amountPiasters")).longValue(), 2);
            request = new ElectroCoPaymentRequest(
                    (String) fields.get("meterId"), pounds, (String) fields.get("clientReference"));
        } catch (RuntimeException e) {
            // not JSON (JacksonException), or a field missing or of the wrong type
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid v2 payment request"));
        }

        ElectroCoPaymentReply reply = electroCo.pay(request);

        HttpStatus status = reply.isPaid() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT;
        return ResponseEntity.status(status).body(toV2(reply));
    }

    @GetMapping("/payments/{clientReference}")
    public ResponseEntity<Map<String, Object>> payment(
            @PathVariable String clientReference,
            @RequestHeader(value = ElectroCoV2Signing.HEADER, required = false) String signature) {

        if (!signedCorrectly("GET", "/v2/payments/" + clientReference, "", signature)) {
            return unsigned();
        }

        return electroCo.findPayment(clientReference)
                .map(reply -> ResponseEntity.ok(toV2(reply)))
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean signedCorrectly(String method, String path, String body, String signature) {
        return signer.matches(ElectroCoV2Signing.canonical(method, path, body), signature);
    }

    private static ResponseEntity<Map<String, Object>> unsigned() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Missing or invalid signature"));
    }

    private static Map<String, Object> toV2(ElectroCoPaymentReply reply) {

        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("clientReference", reply.reference());
        answer.put("result", reply.isPaid() ? "ACCEPTED" : "DECLINED");
        answer.put("receiptId", reply.receiptNumber());
        answer.put("declineCode", reply.errorCode());
        return answer;
    }
}
