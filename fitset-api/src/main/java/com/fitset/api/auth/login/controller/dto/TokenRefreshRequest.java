package com.fitset.api.auth.login.controller.dto;

import com.fitset.api.auth.login.RefreshTokenUseCase;
import jakarta.validation.constraints.NotBlank;

public record TokenRefreshRequest(
        @NotBlank String refreshToken
) {

    public RefreshTokenUseCase.Input toInput() {
        return new RefreshTokenUseCase.Input(refreshToken);
    }
}
