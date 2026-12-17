package com.paylink.billers.mock.electroco;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The fake ElectroCo's web API (REST/JSON). PayLink's ElectroCo adapter
 * calls these URLs over HTTP exactly as it would call the real company.
 */
@RestController
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/mock/electroco")
public class ElectroCoMockController {

    private final ElectroCoSimulator electroCo;

    public ElectroCoMockController(ElectroCoSimulator electroCo) {
        this.electroCo = electroCo;
    }

    @GetMapping("/bills/{meterNumber}")
    public ResponseEntity<ElectroCoBill> bill(@PathVariable String meterNumber) {

        return electroCo.findBill(meterNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/payments")
    public ResponseEntity<ElectroCoPaymentReply> pay(@RequestBody ElectroCoPaymentRequest request) {

        ElectroCoPaymentReply reply = electroCo.pay(request);
        HttpStatus status = reply.isPaid() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT;

        return ResponseEntity.status(status).body(reply);
    }

    @GetMapping("/payments/{reference}")
    public ResponseEntity<ElectroCoPaymentReply> payment(@PathVariable String reference) {

        return electroCo.findPayment(reference)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
