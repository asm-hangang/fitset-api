package com.fitset.api.fixture.auth;

import com.fitset.api.auth.controller.dto.ConsentRequest;
import com.fitset.api.auth.usecase.input.ConsentInput;

public final class ConsentFixture {

    public static final String VERSION = "2026-10-23";

    private ConsentFixture() {}

    public static ConsentInput allAgreed() {
        return allAgreed(VERSION);
    }

    public static ConsentInput allAgreed(String version) {
        return new ConsentInput(version, true, true, true, true);
    }

    public static ConsentInput requiredOnly() {
        return new ConsentInput(VERSION, true, true, true, false);
    }

    public static ConsentInput withoutSensitiveHealth() {
        return new ConsentInput(VERSION, true, true, false, true);
    }

    public static ConsentRequest allAgreedRequest() {
        return new ConsentRequest(VERSION, true, true, true, true);
    }
}
