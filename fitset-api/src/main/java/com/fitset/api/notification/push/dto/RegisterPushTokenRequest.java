package com.fitset.api.notification.push.dto;

import com.fitset.core.domain.notification.PushToken;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank String token
) {

    public PushToken toPushToken(UUID userId) {
        return new PushToken(userId, token);
    }
}
