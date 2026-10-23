package com.fitset.auth.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @Valid ConsentRequest consent
) {
}
