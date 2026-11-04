package com.fitset.domain.social.feed.reaction;

import com.fitset.domain.social.feed.FeedRepository;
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
