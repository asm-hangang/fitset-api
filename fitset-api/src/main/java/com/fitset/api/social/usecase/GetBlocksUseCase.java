package com.fitset.api.social.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.Block;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetBlocksUseCase {

    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                UUID userId,
                String nickname,
                String profileImageUrl,
                Instant blockedAt
        ) {
        }
    }

    public Output execute(Input input) {
        Slice<Block> blocks = blockRepository.findPageByBlockerId(
                input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(
                        blocks.getContent().stream().map(Block::getBlockedId).toList())
                .stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                blocks.getContent().stream()
                        .map(block -> new Output.User(
                                block.getBlockedId(),
                                profileByUserId.get(block.getBlockedId()).getNickname(),
                                profileByUserId.get(block.getBlockedId()).getProfileImageUrl(),
                                block.getCreatedAt()))
                        .toList(),
                blocks.hasNext());
    }
}
