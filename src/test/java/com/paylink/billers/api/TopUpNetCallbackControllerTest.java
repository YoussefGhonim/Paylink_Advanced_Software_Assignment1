package com.paylink.billers.api;

import com.paylink.billers.application.InvalidCallbackException;
import com.paylink.billers.application.RecordingPaymentUpdates;
import com.paylink.billers.application.TopUpNetCallbackService;
import com.paylink.billers.infrastructure.BillerCallbackRepository;
import com.paylink.billers.signing.HmacSigner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class TopUpNetCallbackControllerTest {

    private static final String SECRET = "shared-secret";
    private static final String BODY = "{\"reference\":\"PL-1\",\"transactionId\":\"TUN-1\",\"status\":\"SUCCESS\"}";

    private RecordingPaymentUpdates payments;
    private TopUpNetCallbackController controller;

    @BeforeEach
    void setUp() {

        payments = new RecordingPaymentUpdates(Map.of("PL-1", 42L));
        TopUpNetCallbackService service = new TopUpNetCallbackService(
                mock(BillerCallbackRepository.class), payments, Clock.systemUTC());

        controller = new TopUpNetCallbackController(service, SECRET);
    }

    @Test
    void shouldAcceptCallbackSignedByTopUpNet() {

        ResponseEntity<Map<String, String>> answer = controller.topUpNet(BODY, new HmacSigner(SECRET).sign(BODY));

        assertEquals(HttpStatus.OK, answer.getStatusCode());
        assertEquals("PROCESSED", answer.getBody().get("outcome"));
        assertEquals(1, payments.answers().size());
    }

    @Test
    void shouldRefuseCallbackWithWrongSignature() {

        // someone pretending to be TopUpNet to mark a payment as paid
        ResponseEntity<Map<String, String>> answer = controller.topUpNet(BODY, new HmacSigner("guess").sign(BODY));

        assertEquals(HttpStatus.UNAUTHORIZED, answer.getStatusCode());
        assertEquals(0, payments.answers().size());
    }

    @Test
    void shouldRefuseSignedBodyThatIsNotJson() {

        String body = "not json";

        assertThrows(InvalidCallbackException.class, () ->
                controller.topUpNet(body, new HmacSigner(SECRET).sign(body)));
    }
}
