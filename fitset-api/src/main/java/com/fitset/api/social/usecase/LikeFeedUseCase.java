package com.fitset.api.social.usecase;

import com.fitset.api.social.service.FeedVisibilityService;
import com.fitset.api.user.service.ProfileVerificationService;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedLike;
import com.fitset.core.domain.social.FeedLikedEvent;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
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
    private final FeedVisibilityService feedVisibilityService;
    private final ProfileVerificationService profileVerificationService;
    private final ApplicationEventPublisher eventPublisher;

    public record Input(
            UUID loginUserId,
            UUID feedId
    ) {
    }

    public void execute(Input input) {
        profileVerificationService.verifyProfileExists(input.loginUserId());
        Feed feed = feedVisibilityService.getVisibleFeed(input.loginUserId(), input.feedId());
        if (feedLikeRepository.existsByFeedIdAndUserId(input.feedId(), input.loginUserId())) {
            return;
        }

        feedLikeRepository.save(new FeedLike(input.feedId(), input.loginUserId()));
        eventPublisher.publishEvent(new FeedLikedEvent(feed, input.loginUserId()));
    }
}
