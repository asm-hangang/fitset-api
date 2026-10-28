package com.fitset.admin.social.usecase;

import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.admin.social.service.FeedService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminDeleteFeedUseCase {

    private final FeedRepository feedRepository;
    private final FeedService feedService;

    public record Input(
            UUID feedId
    ) {
    }

    public void execute(Input input) {
        feedService.deleteFeed(feedRepository.getById(input.feedId()));
    }
}
