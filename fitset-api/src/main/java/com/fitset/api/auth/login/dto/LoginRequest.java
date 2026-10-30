package com.fitset.api.auth.login.dto;

import com.fitset.api.auth.consent.dto.ConsentRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @Nullable String authorizationCode,
        @Valid @Nullable ConsentRequest consent
) {
}
