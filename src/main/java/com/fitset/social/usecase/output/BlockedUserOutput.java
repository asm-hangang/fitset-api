package com.fitset.social.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.Block;
import com.fitset.user.domain.UserProfile;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record BlockedUserOutput(
        UUID userId,
        String nickname,
        String profileImageUrl,
        Instant blockedAt
) {

    public static List<BlockedUserOutput> ofAll(List<Block> blocks, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return blocks.stream()
                .map(block -> new BlockedUserOutput(
                        block.getBlockedId(),
                        profileByUserId.get(block.getBlockedId()).getNickname(),
                        profileByUserId.get(block.getBlockedId()).getProfileImageUrl(),
                        block.getCreatedAt()))
                .toList();
    }
}
