package com.fitset.domain.social.feed.domain;

import com.fitset.domain.user.profile.UserProfile;
import java.util.UUID;

public record FeedAuthor(
        UUID userId,
        String nickname,
        String profileImageUrl
) {

    public static FeedAuthor from(UserProfile profile) {
        return new FeedAuthor(profile.getUserId(), profile.getNickname().getValue(), profile.getProfileImageUrl().getValue());
    }
}
