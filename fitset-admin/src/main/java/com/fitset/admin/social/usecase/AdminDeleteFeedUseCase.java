package com.fitset.admin.social.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminDeleteFeedUseCase {

    private final FeedRepository feedRepository;
    private final FeedDeletionService feedDeletionService;

    public record Input(
            UUID feedId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        Feed feed = feedRepository.getById(input.feedId());
        feedDeletionService.deleteFeed(feed);
    }
}
