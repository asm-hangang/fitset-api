package com.fitset.auth.dto;

import com.fitset.auth.domain.ConsentType;
import com.fitset.auth.domain.UserConsent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record ConsentRequest(
        @NotBlank String version,
        @NotNull Boolean ageOver14,
        @NotNull Boolean terms,
        @NotNull Boolean sensitiveHealth,
        @NotNull Boolean analytics
) {

    public List<UserConsent> toConsents(UUID userId) {
        return List.of(
                new UserConsent(userId, ConsentType.AGE_OVER_14, ageOver14, version),
                new UserConsent(userId, ConsentType.TERMS, terms, version),
                new UserConsent(userId, ConsentType.SENSITIVE_HEALTH, sensitiveHealth, version),
                new UserConsent(userId, ConsentType.ANALYTICS, analytics, version));
    }
}
