package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.store.RedisFeedReactionCountStore;
import com.fitset.global.exception.FitsetServerErrorException;
import com.fitset.global.exception.code.ServerErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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
    private final RedisFeedReactionCountStore redisFeedReactionCountStore;

    private final TransactionTemplate transactionTemplate;

    public FeedReactionCounts readAll(List<UUID> feedIds) {
        FeedReactionCounts cachedCounts =
                FeedReactionCounts.of(redisFeedReactionCountStore.findAllByFeedIdIn(feedIds), List.of());
        List<UUID> missingFeedIds = cachedCounts.missingFeedIdsAmong(feedIds);
        if (missingFeedIds.isEmpty()) {
            return cachedCounts;
        }
        List<FeedReactionCount> persistedCounts = feedRepository.findReactionCountsByIdIn(missingFeedIds);
        redisFeedReactionCountStore.saveAllIfAbsent(persistedCounts);

        return cachedCounts.mergedWith(persistedCounts);
    }

    public void addDelta(UUID feedId, FeedReaction reaction, long delta) {
        if (redisFeedReactionCountStore.addIfCached(feedId, reaction, delta)) {
            return;
        }
        feedRepository.findReactionCountsByIdIn(List.of(feedId)).stream()
                .findFirst()
                .ifPresent(persistedCount -> redisFeedReactionCountStore.add(persistedCount, reaction, delta));
    }

    @Transactional(propagation = Propagation.NEVER)
    public void flushReactionCounts() {
        String token = redisFeedReactionCountStore.lock().orElse(null);
        if (token == null) {
            return;
        }
        try {
            List<FeedReactionCount> counts = redisFeedReactionCountStore.startFlush();
            transactionTemplate.executeWithoutResult(status -> {
                counts.forEach(count ->
                        feedRepository.updateReactionCounts(count.feedId(), count.likeCount(), count.commentCount()));
                redisFeedReactionCountStore.verifyOwnership(token);
            });
            redisFeedReactionCountStore.finishFlush(token);
        } finally {
            redisFeedReactionCountStore.unlock(token);
        }
    }

    @Transactional(propagation = Propagation.NEVER)
    public void reconcileReactionCounts(boolean all) {
        if (all) {
            List<UUID> reactedFeedIds = Stream.of(
                            feedLikeRepository.findDistinctFeedIds(),
                            feedCommentRepository.findDistinctFeedIds(),
                            feedRepository.findIdsWithReactionCounts())
                    .flatMap(List::stream)
                    .distinct()
                    .toList();
            redisFeedReactionCountStore.touchAll(reactedFeedIds);
        }

        while (reconcileNextBatch()) {}
    }

    private boolean reconcileNextBatch() {
        String token = waitForLock();
        try {
            List<UUID> feedIds = redisFeedReactionCountStore.claimTouched(token, RECONCILE_CHUNK_SIZE);
            if (feedIds.isEmpty()) {
                return false;
            }
            transactionTemplate.executeWithoutResult(status -> {
                reconcile(feedIds);
                redisFeedReactionCountStore.verifyOwnership(token);
            });
            redisFeedReactionCountStore.finishReconcile(token, feedIds);
            return true;
        } finally {
            redisFeedReactionCountStore.unlock(token);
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
            String lockToken = redisFeedReactionCountStore.lock().orElse(null);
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
