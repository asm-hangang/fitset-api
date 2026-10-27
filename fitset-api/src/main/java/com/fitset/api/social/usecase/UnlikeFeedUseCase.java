package com.fitset.api.social.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UnlikeFeedUseCase {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;

    public record Input(
            UUID loginUserId,
            UUID feedId
    ) {
    }

    public void execute(Input input) {
        if (!feedRepository.existsById(input.feedId())) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }

        feedLikeRepository.deleteByFeedIdAndUserId(input.feedId(), input.loginUserId());
    }
}
