package com.fitset.core.social.service;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import java.util.ArrayList;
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
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Slice<Block> getBlocks(UUID loginUserId, PageQuery pageQuery) {
        return blockRepository.findPageByBlockerId(loginUserId, pageQuery.toPageRequest());
    }

    @Transactional
    public List<UUID> createBlock(UUID loginUserId, UUID userId) {
        if (blockRepository.existsByBlockerIdAndBlockedId(loginUserId, userId)) {
            return List.of();
        }

        blockRepository.save(new Block(loginUserId, userId));
        List<UUID> unfollowedFolloweeIds = new ArrayList<>(2);
        if (unfollow(loginUserId, userId)) {
            unfollowedFolloweeIds.add(userId);
        }
        if (unfollow(userId, loginUserId)) {
            unfollowedFolloweeIds.add(loginUserId);
        }

        return unfollowedFolloweeIds;
    }

    @Transactional
    public void deleteBlock(UUID loginUserId, UUID userId) {
        blockRepository.deleteByBlockerIdAndBlockedId(loginUserId, userId);
    }

    private boolean unfollow(UUID followerId, UUID followeeId) {
        if (followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId) > 0) {
            eventPublisher.publishEvent(new UnfollowedEvent(followerId, followeeId));
            return true;
        }

        return false;
    }
}
