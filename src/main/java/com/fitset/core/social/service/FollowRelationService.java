package com.fitset.core.social.service;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.social.repository.FollowerCountRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class FollowRelationService {
    private final FollowRepository followRepository;
    private final FollowerCountRepository followerCountRepository;
    private final ApplicationEventPublisher eventPublisher;

    void follow(UUID followerId, UUID followeeId) {
        if (followRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId)) {
            return;
        }

        Follow follow = followRepository.save(new Follow(followerId, followeeId));
        eventPublisher.publishEvent(new FollowedEvent(follow));
        followerCountRepository.addFollowerCount(followeeId, 1);
    }

    void unfollow(UUID followerId, UUID followeeId) {
        if (followRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId) > 0) {
            eventPublisher.publishEvent(new UnfollowedEvent(followerId, followeeId));
            followerCountRepository.addFollowerCount(followeeId, -1);
        }
    }
}
