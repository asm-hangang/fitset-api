package com.fitset.admin.user.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.user.profile.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record UserListResponse(
        List<UserResponse> items,
        boolean hasNext
) {

    public record UserResponse(
            UUID id,
            @Nullable String nickname,
            String email,
            AuthProvider provider,
            Instant createdAt
    ) {
    }

    public static UserListResponse of(Slice<SocialUser> users, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new UserListResponse(
                users.getContent().stream()
                        .map(user -> toUser(user, nicknameOf(profileByUserId, user.getId())))
                        .toList(),
                users.hasNext());
    }

    private static @Nullable String nicknameOf(Map<UUID, UserProfile> profileByUserId, UUID userId) {
        return Optional.ofNullable(profileByUserId.get(userId)).map(UserProfile::getNickname).orElse(null);
    }

    private static UserResponse toUser(SocialUser user, @Nullable String nickname) {
        return new UserResponse(user.getId(), nickname, user.getEmail(), user.getProvider(), user.getCreatedAt());
    }
}
