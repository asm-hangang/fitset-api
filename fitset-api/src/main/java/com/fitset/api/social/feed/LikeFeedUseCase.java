package com.fitset.api.social.feed;

import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LikeFeedUseCase {

    private final FeedLikeRepository feedLikeRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        Feed feed = feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());

        if (feedLikeRepository.existsByFeedIdAndUserId(input.feedId(), input.loginUserId())) {
            return;
        }

        feedLikeRepository.save(new FeedLike(input.feedId(), input.loginUserId()));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, input.loginUserId()));
    }
}
