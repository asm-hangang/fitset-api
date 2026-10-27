package com.fitset.api.auth.usecase.input;

import com.fitset.core.domain.auth.ConsentType;
import com.fitset.core.domain.auth.UserConsent;
import java.util.List;
import java.util.UUID;

public record ConsentInput(
        String version,
        boolean ageOver14,
        boolean terms,
        boolean sensitiveHealth,
        boolean analytics
) {

    public List<UserConsent> toConsents(UUID userId) {
        return List.of(
                new UserConsent(userId, ConsentType.AGE_OVER_14, ageOver14, version),
                new UserConsent(userId, ConsentType.TERMS, terms, version),
                new UserConsent(userId, ConsentType.SENSITIVE_HEALTH, sensitiveHealth, version),
                new UserConsent(userId, ConsentType.ANALYTICS, analytics, version));
    }
}
