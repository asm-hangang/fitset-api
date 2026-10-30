package com.fitset.api.social.block;

import com.fitset.api.social.block.mapper.GetBlocksMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Slice<Block> blocks = blockRepository.findPageByBlockerId(input.loginUserId(), getPageRequest(input));
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(blockedIdsOf(blocks));

        return GetBlocksMapper.toOutput(blocks, profiles);
    }

    private static PageRequest getPageRequest(Input input) {
        return PageQuery.of(input.page(), input.limit()).toPageRequest();
    }

    private List<UUID> blockedIdsOf(Slice<Block> blocks) {
        return blocks.getContent().stream().map(Block::getBlockedId).toList();
    }
}
