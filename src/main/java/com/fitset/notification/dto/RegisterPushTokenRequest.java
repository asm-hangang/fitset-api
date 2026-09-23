package com.fitset.notification.dto;

import com.fitset.notification.domain.PushToken;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record RegisterPushTokenRequest(
        @NotBlank @Size(max = 512) String token
) {

    public PushToken toPushToken(UUID userId) {
        return new PushToken(userId, token);
    }
}
