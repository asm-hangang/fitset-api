package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.repository.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedReader {

    private final FeedRepository feedRepository;
    private final BlockRepository blockRepository;

    public Feed readVisible(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return feed;
    }
}
