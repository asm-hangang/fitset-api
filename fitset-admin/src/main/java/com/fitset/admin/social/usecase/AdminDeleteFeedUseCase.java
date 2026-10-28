package com.fitset.admin.social.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminDeleteFeedUseCase {

    private final FeedRepository feedRepository;
    private final FeedDeletionService feedDeletionService;

    public record Input(
            UUID feedId
    ) {
    }

    public void execute(Input input) {
        feedDeletionService.deleteFeed(feedRepository.getById(input.feedId()));
    }
}
