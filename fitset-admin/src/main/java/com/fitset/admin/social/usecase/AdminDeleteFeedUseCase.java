package com.fitset.admin.social.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.service.FeedService;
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
        feedService.deleteFeed(feedRepository.findById(input.feedId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND)));
    }
}
