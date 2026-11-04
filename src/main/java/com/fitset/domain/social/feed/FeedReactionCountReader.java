package com.fitset.domain.social.feed;

import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedReactionCountReader {

    private final FeedRepository feedRepository;
    private final FeedReactionDeltaRepository feedReactionDeltaRepository;

    public FeedReactionCounts read(Collection<UUID> feedIds) {
        return FeedReactionCounts.of(
                feedRepository.findReactionCountsByIdIn(feedIds),
                feedReactionDeltaRepository.findAllByFeedIdIn(feedIds));
    }
}
