package com.fitset.admin.user.usecase.output;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.user.UserProfile;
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
