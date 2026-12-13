package com.paylink.billers.mock.topupnet;

import com.paylink.billers.signing.HmacSigner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Finishes one recharge at once and sends its callback(s); returns how many were sent. */
    public int completeNow(String reference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
