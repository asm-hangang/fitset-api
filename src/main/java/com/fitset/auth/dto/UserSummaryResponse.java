package com.fitset.auth.dto;

import com.fitset.user.dto.UserSummary;
import java.util.UUID;

public record UserSummaryResponse(UUID id, String provider, String email) {

    public static UserSummaryResponse from(UserSummary user) {
        return new UserSummaryResponse(user.id(), user.provider(), user.email());
    }
}
