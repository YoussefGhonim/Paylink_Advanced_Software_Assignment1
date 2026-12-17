package com.paylink.billers.mock.topupnet;

import com.paylink.billers.signing.HmacSigner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of the fake TopUpNet that calls PayLink back later, the way the
 * real company does "minutes later" (brief 2.4). Each callback body is
 * signed with the secret PayLink and TopUpNet share.
 */
public class TopUpNetCallbackSender {

    private static final Logger LOG = LoggerFactory.getLogger(TopUpNetCallbackSender.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final TopUpNetSimulator topUpNet;
    private final CallbackPoster poster;
    private final HmacSigner signer;
    private final Duration delay;

    public TopUpNetCallbackSender(
            TopUpNetSimulator topUpNet, CallbackPoster poster, HmacSigner signer, Duration delay) {
        this.topUpNet = topUpNet;
        this.poster = poster;
        this.signer = signer;
        this.delay = delay;
    }

    /** Runs by itself every few seconds while PayLink is running. */
    @Scheduled(fixedDelayString = "${paylink.mock-billers.topupnet.check-every:PT5S}")
    public void sendDueCallbacks() {

        for (String reference : topUpNet.waitingLongerThan(delay)) {
            completeNow(reference);
        }
    }

    /** Finishes one recharge at once and sends its callback(s); returns how many were sent. */
    public int completeNow(String reference) {

        List<TopUpCallback> callbacks = topUpNet.complete(reference);

        for (TopUpCallback callback : callbacks) {
            String body = toJson(callback.result());

            try {
                poster.post(callback.callbackUrl(), body, signer.sign(body));
            } catch (RuntimeException e) {
                LOG.warn("Fake TopUpNet could not deliver callback for {}: {}", reference, e.getMessage());
            }
        }

        return callbacks.size();
    }

    private static String toJson(TopUpStatus result) {

        Map<String, String> body = new LinkedHashMap<>();
        body.put("reference", result.reference());
        body.put("transactionId", result.transactionId());
        body.put("status", result.status());
        body.put("reason", result.reason());

        return JSON.writeValueAsString(body);
    }
}
