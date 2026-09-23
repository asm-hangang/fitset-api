package com.fitset.social.dto;

import com.fitset.user.domain.UserProfile;
import java.util.UUID;

public record UserSummaryResponse(
        UUID userId,
        String nickname,
        String profileImageUrl
) {

    public static UserSummaryResponse of(UserProfile profile) {
        return new UserSummaryResponse(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
    }
}
