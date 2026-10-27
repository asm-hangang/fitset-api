package com.fitset.api.social.usecase.output;

import com.fitset.core.domain.user.UserProfile;
import java.util.UUID;

public record UserSummaryOutput(
        UUID userId,
        String nickname,
        String profileImageUrl
) {

    public static UserSummaryOutput of(UserProfile profile) {
        return new UserSummaryOutput(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
    }
}
