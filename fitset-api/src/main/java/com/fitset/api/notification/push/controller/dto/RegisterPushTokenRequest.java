package com.fitset.api.notification.push.controller.dto;

import com.fitset.api.notification.push.RegisterPushTokenUseCase;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank String token
) {

    public RegisterPushTokenUseCase.Input toInput(UUID loginUserId) {
        return new RegisterPushTokenUseCase.Input(loginUserId, token);
    }
}
