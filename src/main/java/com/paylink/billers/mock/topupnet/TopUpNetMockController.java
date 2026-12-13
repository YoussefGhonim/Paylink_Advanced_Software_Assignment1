package com.paylink.billers.mock.topupnet;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * The fake TopUpNet's web API (REST/JSON). A recharge is answered with 202
 * Accepted; the result arrives later through the callback.
 */
@RestController
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/mock/topupnet")
public class TopUpNetMockController {

    private final TopUpNetSimulator topUpNet;
    private final TopUpNetCallbackSender callbackSender;

    public TopUpNetMockController(TopUpNetSimulator topUpNet, TopUpNetCallbackSender callbackSender) {
        this.topUpNet = topUpNet;
        this.callbackSender = callbackSender;
    }

    @PostMapping("/topups")
    public ResponseEntity<TopUpStatus> topUp(@RequestBody TopUpRequest request) {

        TopUpStatus answer = topUpNet.accept(request);
        HttpStatus status = TopUpStatus.REJECTED.equals(answer.status())
                ? HttpStatus.UNPROCESSABLE_CONTENT
                : HttpStatus.ACCEPTED;

        return ResponseEntity.status(status).body(answer);
    }

    @GetMapping("/topups/{reference}")
    public ResponseEntity<TopUpStatus> status(@PathVariable String reference) {

        return topUpNet.findTopUp(reference)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Test shortcut: finish a recharge now instead of waiting, and call PayLink back. */
    @PostMapping("/topups/{reference}/complete")
    public ResponseEntity<Map<String, Integer>> completeNow(@PathVariable String reference) {
        return ResponseEntity.ok(Map.of("callbacksSent", callbackSender.completeNow(reference)));
    }
}
