package com.fitset.api.social.feed;

import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UnlikeFeedUseCase {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;

    public record Input(
            UUID loginUserId,
            UUID feedId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        feedRepository.verifyExistsById(input.feedId());

        feedLikeRepository.deleteByFeedIdAndUserId(input.feedId(), input.loginUserId());
    }
}
