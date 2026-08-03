package com.fitset.auth.dto;

import com.fitset.user.dto.UserSummary;
import java.util.UUID;

/**
 * 로그인 응답에 포함되는 사용자 요약.
 */
public record UserSummaryResponse(UUID id, String provider, String email) {

    public static UserSummaryResponse from(UserSummary user) {
        return new UserSummaryResponse(user.id(), user.provider(), user.email());
    }
}
