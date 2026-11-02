package com.fitset.domain.social.block;

import com.fitset.api.dto.BlockListResponse;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.UnfollowedEvent;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher eventPublisher;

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
        int unfollowed = followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
        int unfollowedBy = followRepository.deleteByFollowerIdAndFolloweeId(userId, loginUserId);
        userProfileRepository.addFollowerCount(userId, -unfollowed);
        userProfileRepository.addFollowerCount(loginUserId, -unfollowedBy);
        eventPublisher.publishEvent(new UnfollowedEvent(loginUserId, userId));
        eventPublisher.publishEvent(new UnfollowedEvent(userId, loginUserId));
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
