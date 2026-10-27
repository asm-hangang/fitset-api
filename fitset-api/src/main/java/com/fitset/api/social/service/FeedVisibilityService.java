package com.fitset.api.social.service;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedVisibilityService {

    private final FeedRepository feedRepository;
    private final BlockRepository blockRepository;

    public Feed getVisibleFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, feed.getUserId()));

        return feed;
    }
}
