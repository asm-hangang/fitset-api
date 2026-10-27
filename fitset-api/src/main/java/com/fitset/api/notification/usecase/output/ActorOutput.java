package com.fitset.api.notification.usecase.output;

import com.fitset.core.domain.user.UserProfile;
import java.util.UUID;

public record ActorOutput(
        UUID userId,
        String nickname,
        String profileImageUrl
) {

    public static ActorOutput of(UserProfile profile) {
        return new ActorOutput(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
    }
}
