package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedLike;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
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

    @Transactional
    public void likeFeed(UUID loginUserId, UUID feedId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, loginUserId));
        eventPublisher.publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1));
    }

    @Transactional
    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        feedRepository.verifyExistsById(feedId);

        if (feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId) > 0) {
            eventPublisher.publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1));
        }
    }
}
