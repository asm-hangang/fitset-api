package com.fitset.core.social.service;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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

    void verifyNotBlockedBetween(UUID userId, UUID otherUserId) {
        if (blockRepository.existsBetween(userId, otherUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Transactional(readOnly = true)
    public BlockListResponse getBlocks(UUID loginUserId, PageQuery pageQuery) {
        Slice<Block> blocks = blockRepository.findPageByBlockerId(loginUserId, pageQuery.toPageRequest());
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(blockedIdsOf(blocks));

        return BlockListResponse.of(blocks, profiles);
    }

    @Transactional
    public void createBlock(UUID loginUserId, UUID userId) {
        verifyUserExists(userId);
        if (blockRepository.existsByBlockerIdAndBlockedId(loginUserId, userId)) {
            return;
        }

        blockRepository.save(new Block(loginUserId, userId));

        unfollow(loginUserId, userId);
        unfollow(userId, loginUserId);
    }

    @Transactional
    public void deleteBlock(UUID loginUserId, UUID userId) {
        blockRepository.deleteByBlockerIdAndBlockedId(loginUserId, userId);
    }

    private void unfollow(UUID followerId, UUID followeeId) {
        if (followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId) > 0) {
            eventPublisher.publishEvent(new UnfollowedEvent(followerId, followeeId));
            userProfileRepository.addFollowerCount(followeeId, -1);
        }
    }

    private static List<UUID> blockedIdsOf(Slice<Block> blocks) {
        return blocks.getContent().stream().map(Block::getBlockedId).toList();
    }

    private void verifyUserExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
