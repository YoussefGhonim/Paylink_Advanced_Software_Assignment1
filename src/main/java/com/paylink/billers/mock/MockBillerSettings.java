package com.paylink.billers.mock;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** The current behaviour of every fake biller, by biller code (ELECTROCO, AQUACO, TOPUPNET). */
public class MockBillerSettings {

    private final Map<String, MockSettings> settingsByBiller = new TreeMap<>();

    public MockBillerSettings(Map<String, MockSettings> settingsByBiller) {
        this.settingsByBiller.putAll(settingsByBiller);
    }

    public MockSettings of(String billerCode) {

        MockSettings settings = settingsByBiller.get(billerCode);

        if (settings == null) {
            throw new IllegalArgumentException("No fake biller " + billerCode);
        }

        return settings;
    }

    public Optional<MockSettings> find(String billerCode) {
        return Optional.ofNullable(settingsByBiller.get(billerCode));
    }
}
