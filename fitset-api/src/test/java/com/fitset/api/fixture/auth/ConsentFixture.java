package com.fitset.api.fixture.auth;

import com.fitset.api.auth.consent.controller.dto.ConsentRequest;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import java.util.List;
import java.util.UUID;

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

    public static List<UserConsent> consents(UUID userId, ConsentRequest request) {
        return List.of(
                new UserConsent(userId, ConsentType.AGE_OVER_14, request.ageOver14(), request.version()),
                new UserConsent(userId, ConsentType.TERMS, request.terms(), request.version()),
                new UserConsent(userId, ConsentType.SENSITIVE_HEALTH, request.sensitiveHealth(), request.version()),
                new UserConsent(userId, ConsentType.ANALYTICS, request.analytics(), request.version()));
    }
}
