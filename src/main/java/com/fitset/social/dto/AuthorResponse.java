package com.fitset.social.dto;

import com.fitset.user.domain.UserProfile;
import java.util.UUID;

public record AuthorResponse(
        UUID userId,
        String nickname,
        String profileImageUrl
) {

    public static AuthorResponse of(UserProfile profile) {
        return new AuthorResponse(profile.getUserId(), profile.getNickname(), profile.getProfileImageUrl());
    }
}
