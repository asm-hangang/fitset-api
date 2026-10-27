package com.fitset.notification.controller.dto;

import com.fitset.notification.usecase.RegisterPushTokenUseCase;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank String token
) {

    public RegisterPushTokenUseCase.Input toInput(UUID loginUserId) {
        return new RegisterPushTokenUseCase.Input(loginUserId, token);
    }
}
