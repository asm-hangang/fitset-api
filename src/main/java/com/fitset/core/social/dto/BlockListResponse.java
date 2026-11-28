package com.fitset.core.social.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.social.domain.Block;
import com.fitset.core.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public record BlockListResponse(
        List<UserResponse> items,
        boolean hasNext
) {

    public record UserResponse(
            UUID userId,
            String nickname,
            String profileImageUrl,
            Instant blockedAt
    ) {
    }

    public static BlockListResponse of(Slice<Block> blocks, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new BlockListResponse(
                blocks.getContent().stream()
                        .map(block -> toUser(block, requireNonNull(profileByUserId.get(block.getBlockedId()))))
                        .toList(),
                blocks.hasNext());
    }

    private static UserResponse toUser(Block block, UserProfile profile) {
        return new UserResponse(
                block.getBlockedId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                block.getCreatedAt());
    }
}
