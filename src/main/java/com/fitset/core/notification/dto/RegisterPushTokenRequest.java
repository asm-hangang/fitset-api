package com.fitset.api.dto;

import com.fitset.domain.notification.push.PushToken;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank String token
) {

    public PushToken toPushToken(UUID userId) {
        return new PushToken(userId, token);
    }
}
