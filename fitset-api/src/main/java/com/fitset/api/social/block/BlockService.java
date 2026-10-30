package com.fitset.api.social.block;

import com.fitset.api.social.block.dto.BlockListResponse;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BlockService {

    private final BlockRepository blockRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

    @Transactional(readOnly = true)
    public BlockListResponse getBlocks(UUID loginUserId, int page, int limit) {
        Slice<Block> blocks = blockRepository.findPageByBlockerId(loginUserId, getPageRequest(page, limit));
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(blockedIdsOf(blocks));

        return BlockListResponse.of(blocks, profiles);
    }

    @Transactional
    public void createBlock(UUID loginUserId, UUID userId) {
        userProfileRepository.verifyExistsByUserId(userId);

        if (blockRepository.existsByBlockerIdAndBlockedId(loginUserId, userId)) {
            return;
        }

        blockRepository.save(new Block(loginUserId, userId));
        followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
        followRepository.deleteByFollowerIdAndFolloweeId(userId, loginUserId);
    }

    @Transactional
    public void deleteBlock(UUID loginUserId, UUID userId) {
        blockRepository.deleteByBlockerIdAndBlockedId(loginUserId, userId);
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> blockedIdsOf(Slice<Block> blocks) {
        return blocks.getContent().stream().map(Block::getBlockedId).toList();
    }
}
