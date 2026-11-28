package com.fitset.core.auth.dto;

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
