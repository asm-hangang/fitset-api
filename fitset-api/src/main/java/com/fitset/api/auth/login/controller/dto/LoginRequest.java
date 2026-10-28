package com.fitset.api.auth.login.controller.dto;

import com.fitset.api.auth.consent.controller.dto.ConsentRequest;
import com.fitset.api.auth.login.LoginUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @Nullable String authorizationCode,
        @Valid @Nullable ConsentRequest consent
) {

    public LoginUseCase.Input toInput() {
        return new LoginUseCase.Input(
                provider,
                providerToken,
                authorizationCode,
                consent == null ? null : new LoginUseCase.Input.Consent(
                        consent.version(), consent.ageOver14(), consent.terms(), consent.sensitiveHealth(), consent.analytics()));
    }
}
