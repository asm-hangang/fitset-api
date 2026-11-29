package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.repository.FeedReactionCountRedisRepository;
import com.fitset.core.social.repository.FeedRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedReactionCountReader {

    private final FeedReactionCountRedisRepository feedReactionCountRedisRepository;
    private final FeedRepository feedRepository;

    public FeedReactionCounts readAll(List<UUID> feedIds) {
        List<FeedReactionCount> cachedCounts = feedReactionCountRedisRepository.findAllByFeedIdIn(feedIds);
        Set<UUID> cachedFeedIds =
                cachedCounts.stream().map(FeedReactionCount::feedId).collect(toUnmodifiableSet());
        List<UUID> missingFeedIds = feedIds.stream()
                .filter(feedId -> !cachedFeedIds.contains(feedId))
                .toList();
        if (missingFeedIds.isEmpty()) {
            return FeedReactionCounts.of(cachedCounts, List.of());
        }
        List<FeedReactionCount> persistedCounts = feedRepository.findReactionCountsByIdIn(missingFeedIds);
        feedReactionCountRedisRepository.saveAllIfAbsent(persistedCounts);

        return FeedReactionCounts.of(cachedCounts, persistedCounts);
    }
}
