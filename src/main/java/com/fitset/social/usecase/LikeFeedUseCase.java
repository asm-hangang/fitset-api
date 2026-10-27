package com.fitset.social.usecase;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedLike;
import com.fitset.social.domain.FeedLikedEvent;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.service.FeedService;
import com.fitset.user.service.UserProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class LikeFeedUseCase {

    private final FeedLikeRepository feedLikeRepository;
    private final FeedService feedService;
    private final UserProfileService userProfileService;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId
    ) {
    }

    public void execute(Input input) {
        userProfileService.verifyProfileExists(input.loginUserId());
        Feed feed = feedService.getVisibleFeed(input.loginUserId(), input.feedId());
        if (feedLikeRepository.existsByFeedIdAndUserId(input.feedId(), input.loginUserId())) {
            return;
        }

        feedLikeRepository.save(new FeedLike(input.feedId(), input.loginUserId()));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, input.loginUserId()));
    }
}
