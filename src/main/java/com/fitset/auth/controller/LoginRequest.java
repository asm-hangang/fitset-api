package com.fitset.auth.controller;

import com.fitset.auth.usecase.LoginUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @Valid ConsentRequest consent
) {

    public LoginUseCase.Input toInput() {
        return new LoginUseCase.Input(provider, providerToken, consent == null ? null : consent.toInput());
    }
}
