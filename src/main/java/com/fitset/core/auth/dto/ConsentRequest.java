package com.fitset.core.auth.dto;

import com.fitset.core.auth.domain.UserConsents;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConsentRequest(
        @NotBlank String version,
        @NotNull Boolean ageOver14,
        @NotNull Boolean terms,
        @NotNull Boolean sensitiveHealth,
        @NotNull Boolean analytics
) {

    public UserConsents toConsents(UUID userId) {
        return UserConsents.of(userId, version, ageOver14, terms, sensitiveHealth, analytics);
    }
}
