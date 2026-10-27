package com.fitset.user.usecase.output;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.UUID;

public record UserSummaryOutput(
        UUID id,
        String nickname,
        String email,
        AuthProvider provider,
        Instant createdAt
) {

    public static UserSummaryOutput of(SocialUser user, UserProfile profile) {
        return new UserSummaryOutput(
                user.getId(),
                profile == null ? null : profile.getNickname(),
                user.getEmail(),
                user.getProvider(),
                user.getCreatedAt());
    }
}
