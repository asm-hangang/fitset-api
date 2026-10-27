package com.fitset.auth.controller.dto;

import com.fitset.auth.usecase.RefreshTokenUseCase;
import jakarta.validation.constraints.NotBlank;

public record TokenRefreshRequest(
        @NotBlank String refreshToken
) {

    public RefreshTokenUseCase.Input toInput() {
        return new RefreshTokenUseCase.Input(refreshToken);
    }
}
