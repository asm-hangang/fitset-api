package com.fitset.core.notification.dto;

import com.fitset.core.notification.domain.PushToken;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank String token
) {

    public PushToken toPushToken(UUID userId) {
        return new PushToken(userId, token);
    }
}
