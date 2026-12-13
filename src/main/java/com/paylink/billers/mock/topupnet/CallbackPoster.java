package com.paylink.billers.mock.topupnet;

/** Sends one signed callback over HTTP (a fake in tests). */
@FunctionalInterface
public interface CallbackPoster {

    void post(String url, String jsonBody, String signature);
}
