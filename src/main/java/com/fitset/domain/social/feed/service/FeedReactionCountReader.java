package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.feed.domain.FeedReactionCounts;
import com.fitset.domain.social.feed.repository.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedReactionCountReader {

    private final FeedRepository feedRepository;
    private final FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;

    public FeedReactionCounts read(Collection<UUID> feedIds) {
        return FeedReactionCounts.of(
                feedRepository.findReactionCountsByIdIn(feedIds),
                feedReactionDeltaRedisRepository.findAllByFeedIdIn(feedIds));
    }
}
