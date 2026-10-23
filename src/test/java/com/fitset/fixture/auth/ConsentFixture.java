package com.fitset.fixture.auth;

import com.fitset.auth.dto.ConsentRequest;

public final class ConsentFixture {

    public static final String VERSION = "2026-10-23";

    private ConsentFixture() {}

    public static ConsentRequest allAgreed() {
        return allAgreed(VERSION);
    }

    public static ConsentRequest allAgreed(String version) {
        return new ConsentRequest(version, true, true, true, true);
    }

    public static ConsentRequest requiredOnly() {
        return new ConsentRequest(VERSION, true, true, true, false);
    }

    public static ConsentRequest withoutSensitiveHealth() {
        return new ConsentRequest(VERSION, true, true, false, true);
    }
}
