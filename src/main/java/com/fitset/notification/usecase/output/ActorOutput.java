package com.fitset.notification.usecase.output;

import com.fitset.user.domain.UserProfile;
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
