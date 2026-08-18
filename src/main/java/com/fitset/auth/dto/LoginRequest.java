package com.fitset.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @NotNull Boolean agreedToPrivacyPolicy
) {
}
