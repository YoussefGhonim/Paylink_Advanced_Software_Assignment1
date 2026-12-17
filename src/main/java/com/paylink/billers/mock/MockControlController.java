package com.paylink.billers.mock;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * Lets a tester change how a fake biller behaves while PayLink runs, to
 * act out the hard cases: slow answers, refusals, duplicate callbacks.
 */
@RestController
@RequestMapping("/mock/control")
@ConditionalOnProperty(name = "paylink.mock-billers.enabled", havingValue = "true", matchIfMissing = true)
public class MockControlController {

    private final MockBillerSettings billers;

    public MockControlController(MockBillerSettings billers) {
        this.billers = billers;
    }

    @GetMapping("/{billerCode}")
    public ResponseEntity<MockControlView> current(@PathVariable String billerCode) {

        return billers.find(billerCode)
                .map(settings -> ResponseEntity.ok(MockControlView.of(billerCode, settings)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{billerCode}")
    public ResponseEntity<MockControlView> change(
            @PathVariable String billerCode, @RequestBody MockControlRequest request) {

        return billers.find(billerCode)
                .map(settings -> {
                    apply(settings, request);
                    return ResponseEntity.ok(MockControlView.of(billerCode, settings));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private static void apply(MockSettings settings, MockControlRequest request) {

        Duration min = request.minDelayMillis() == null
                ? settings.getMinDelay()
                : Duration.ofMillis(request.minDelayMillis());
        Duration max = request.maxDelayMillis() == null
                ? settings.getMaxDelay()
                : Duration.ofMillis(request.maxDelayMillis());

        settings.setDelay(min, max);

        if (request.refuseAll() != null) {
            settings.setRefuseAll(request.refuseAll());
        }

        if (request.duplicateCallbacks() != null) {
            settings.setDuplicateCallbacks(request.duplicateCallbacks());
        }
    }
}
