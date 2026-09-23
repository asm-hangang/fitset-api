package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Block;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record BlockedUserResponse(
        UUID userId,
        String nickname,
        String profileImageUrl,
        Instant blockedAt
) {

    public static List<BlockedUserResponse> ofAll(List<Block> blocks, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return blocks.stream()
                .map(block -> {
                    UserProfile profile = profileByUserId.get(block.getBlockedId());
                    return new BlockedUserResponse(
                            block.getBlockedId(),
                            profile.getNickname(),
                            profile.getProfileImageUrl(),
                            block.getCreatedAt());
                })
                .toList();
    }
}
