package com.paylink.billers.mock.electroco;

import com.paylink.billers.integration.electroco.v2.ElectroCoV2Signing;
import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.RecordingPause;
import com.paylink.billers.signing.HmacSigner;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ElectroCoV2MockControllerTest {

    private static final String SECRET = "electroco-secret";
    private static final String METER = "12345678901";

    private final HmacSigner signer = new HmacSigner(SECRET);
    private final ElectroCoSimulator electroCo = new ElectroCoSimulator(
            new MockBillBook(Map.of(METER, new BigDecimal("350.00"))),
            new MockSettings(Duration.ZERO, Duration.ZERO),
            new RecordingPause());
    private final ElectroCoV2MockController controller = new ElectroCoV2MockController(electroCo, SECRET);

    @Test
    void shouldRefuseUnsignedRequest() {

        assertEquals(HttpStatus.UNAUTHORIZED, controller.bill(METER, null).getStatusCode());
    }

    @Test
    void shouldAnswerSignedInquiryInPiasters() {

        String signature = signer.sign(ElectroCoV2Signing.canonical("GET", "/v2/bills/" + METER, ""));

        ResponseEntity<Map<String, Object>> answer = controller.bill(METER, signature);

        assertEquals(35000L, answer.getBody().get("duePiasters"));
    }

    @Test
    void shouldTakeSignedPaymentInPiasters() {

        String body = "{\"meterId\":\"12345678901\",\"amountPiasters\":10000,\"clientReference\":\"PL-1\"}";
        String signature = signer.sign(ElectroCoV2Signing.canonical("POST", "/v2/payments", body));

        ResponseEntity<Map<String, Object>> answer = controller.pay(body, signature);

        assertEquals("ACCEPTED", answer.getBody().get("result"));
        assertEquals(new BigDecimal("250.00"), electroCo.findBill(METER).orElseThrow().amountDue());
    }
}
