package com.fitset.core.social.domain;

import com.fitset.core.user.domain.UserProfile;
import java.util.UUID;

public record FeedAuthor(UUID userId, String nickname, String profileImageUrl) {

    public static FeedAuthor from(UserProfile profile) {
        return new FeedAuthor(
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue());
    }
}
