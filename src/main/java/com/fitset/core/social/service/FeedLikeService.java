package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.event.FeedLikedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedLikeService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<UUID> findFeedIdsLikedBy(UUID userId, Collection<UUID> feedIds) {
        return feedLikeRepository.findFeedIdsLikedBy(userId, feedIds);
    }

    @Transactional(readOnly = true)
    public boolean isLikedBy(UUID feedId, UUID userId) {
        return feedLikeRepository.existsByFeedIdAndUserId(feedId, userId);
    }

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        verifyMyProfileExists(loginUserId);

        Feed feed = requireFeed(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        FeedLike like = feed.likeBy(loginUserId, blocked);

        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(like);
        eventPublisher.publishEvent(new FeedLikedEvent(feed, loginUserId));
        eventPublisher.publishEvent(FeedReactionChangedEvent.liked(feedId));
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        verifyFeedExists(feedId);

        if (feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId) > 0) {
            eventPublisher.publishEvent(FeedReactionChangedEvent.unliked(feedId));
        }
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private Feed requireFeed(UUID id) {
        return feedRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private void verifyFeedExists(UUID id) {
        if (!feedRepository.existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
    }
}
