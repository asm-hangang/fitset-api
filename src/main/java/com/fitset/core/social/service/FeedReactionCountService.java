package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.event.FeedReactionCountsFlushedEvent;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedReactionCountRedisRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.global.exception.FitsetServerErrorException;
import com.fitset.global.exception.code.ServerErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class FeedReactionCountService {

    private static final int RECONCILE_CHUNK_SIZE = 500;
    private static final int LOCK_ATTEMPTS = 100;
    private static final Duration LOCK_RETRY_INTERVAL = Duration.ofMillis(100);

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedReactionCountRedisRepository feedReactionCountRedisRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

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

    public void addDelta(UUID feedId, FeedReaction reaction, long delta) {
        feedRepository.findReactionCountsByIdIn(List.of(feedId)).stream()
                .findFirst()
                .ifPresent(persistedCount -> feedReactionCountRedisRepository.add(persistedCount, reaction, delta));
    }

    @Transactional
    public void flushReactionCounts() {
        String lockToken = feedReactionCountRedisRepository.lock().orElse(null);
        if (lockToken == null) {
            return;
        }

        feedReactionCountRedisRepository
                .startFlush()
                .forEach(count ->
                        feedRepository.updateReactionCounts(count.feedId(), count.likeCount(), count.commentCount()));

        eventPublisher.publishEvent(new FeedReactionCountsFlushedEvent(lockToken));
    }

    public void finishFlush(String lockToken) {
        feedReactionCountRedisRepository.finishFlush();
        feedReactionCountRedisRepository.unlock(lockToken);
    }

    public void releaseFlushLock(String lockToken) {
        feedReactionCountRedisRepository.unlock(lockToken);
    }

    public void reconcileReactionCounts(boolean all) {
        if (all) {
            List<UUID> reactedFeedIds = Stream.of(
                            feedLikeRepository.findDistinctFeedIds(),
                            feedCommentRepository.findDistinctFeedIds(),
                            feedRepository.findIdsWithReactionCounts())
                    .flatMap(List::stream)
                    .distinct()
                    .toList();
            feedReactionCountRedisRepository.touchAll(reactedFeedIds);
        }

        Stream.generate(() -> feedReactionCountRedisRepository.popTouched(RECONCILE_CHUNK_SIZE))
                .takeWhile(feedIds -> !feedIds.isEmpty())
                .forEach(this::reconcileLocked);
    }

    private void reconcileLocked(List<UUID> feedIds) {
        String lockToken = waitForLock();
        try {
            transactionTemplate.executeWithoutResult(status -> reconcile(feedIds));
            feedReactionCountRedisRepository.deleteAllByFeedIdIn(feedIds);
        } catch (RuntimeException e) {
            feedReactionCountRedisRepository.touchAll(feedIds);
            throw e;
        } finally {
            feedReactionCountRedisRepository.unlock(lockToken);
        }
    }

    private void reconcile(List<UUID> feedIds) {
        FeedCounts likeCounts = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(feedIds));
        FeedCounts commentCounts = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(feedIds));
        feedIds.forEach(feedId ->
                feedRepository.updateReactionCounts(feedId, likeCounts.countOf(feedId), commentCounts.countOf(feedId)));
    }

    private String waitForLock() {
        for (int attempt = 0; attempt < LOCK_ATTEMPTS; attempt++) {
            String lockToken = feedReactionCountRedisRepository.lock().orElse(null);
            if (lockToken != null) {
                return lockToken;
            }
            sleep(LOCK_RETRY_INTERVAL);
        }
        throw new FitsetServerErrorException(ServerErrorCode.INTERNAL_ERROR);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FitsetServerErrorException(ServerErrorCode.INTERNAL_ERROR);
        }
    }
}
