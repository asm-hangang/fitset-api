package com.fitset.core.social.facade;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.core.social.service.BlockService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BlockFacade {

    private final BlockService blockService;
    private final ProfileService profileService;

    @Transactional(readOnly = true)
    public BlockListResponse getBlocks(UUID loginUserId, PageQuery pageQuery) {
        Slice<Block> blocks = blockService.getBlocks(loginUserId, pageQuery);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(blockedIdsOf(blocks));

        return BlockListResponse.of(blocks, profiles);
    }

    @Transactional
    public void createBlock(UUID loginUserId, UUID userId) {
        profileService.verifyExistsByUserId(userId);
        List<UUID> unfollowedFolloweeIds = blockService.createBlock(loginUserId, userId);
        for (UUID followeeId : unfollowedFolloweeIds) {
            profileService.addFollowerCount(followeeId, -1);
        }
    }

    public void deleteBlock(UUID loginUserId, UUID userId) {
        blockService.deleteBlock(loginUserId, userId);
    }

    private static List<UUID> blockedIdsOf(Slice<Block> blocks) {
        return blocks.getContent().stream().map(Block::getBlockedId).toList();
    }
}
