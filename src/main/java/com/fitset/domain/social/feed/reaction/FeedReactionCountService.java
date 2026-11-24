package com.fitset.domain.social.feed.reaction;

import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedCounts;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionCountsFlushedEvent;
import com.fitset.domain.social.feed.domain.FeedReactionFlush;
import com.fitset.domain.social.feed.domain.FeedReactionFlushBatch;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.repository.FeedReactionFlushRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.global.error.FitsetServerErrorException;
import com.fitset.global.error.ServerErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
    private static final Duration FLUSH_RECORD_RETENTION = Duration.ofDays(1);

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;
    private final FeedReactionFlushRepository feedReactionFlushRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;

    public void addDelta(UUID feedId, FeedReaction reaction, long delta) {
        feedReactionDeltaRedisRepository.add(feedId, reaction, delta);
    }

    @Transactional
    public void flushReactionCounts() {
        String lockToken = feedReactionDeltaRedisRepository.lock().orElse(null);
        if (lockToken == null) {
            return;
        }

        feedReactionDeltaRedisRepository.startFlush(UUID.randomUUID()).ifPresent(this::applyOnce);

        eventPublisher.publishEvent(new FeedReactionCountsFlushedEvent(lockToken));
    }

    public void finishFlush(String lockToken) {
        feedReactionDeltaRedisRepository.finishFlush();
        feedReactionDeltaRedisRepository.unlock(lockToken);
    }

    public void releaseFlushLock(String lockToken) {
        feedReactionDeltaRedisRepository.unlock(lockToken);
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
            feedReactionDeltaRedisRepository.touchAll(reactedFeedIds);
        }

        Stream.generate(() -> feedReactionDeltaRedisRepository.popTouched(RECONCILE_CHUNK_SIZE))
                .takeWhile(feedIds -> !feedIds.isEmpty())
                .forEach(this::reconcileLocked);

        transactionTemplate.executeWithoutResult(status ->
                feedReactionFlushRepository.deleteAllByCreatedAtBefore(Instant.now().minus(FLUSH_RECORD_RETENTION)));
    }

    private void applyOnce(FeedReactionFlushBatch batch) {
        if (feedReactionFlushRepository.existsByBatchId(batch.batchId())) {
            return;
        }
        feedReactionFlushRepository.save(new FeedReactionFlush(batch.batchId()));
        batch.deltas().forEach(delta ->
                feedRepository.addReactionCounts(delta.feedId(), delta.likeCount(), delta.commentCount()));
    }

    private void reconcileLocked(List<UUID> feedIds) {
        String lockToken = waitForLock();
        try {
            transactionTemplate.executeWithoutResult(status -> reconcile(feedIds));
        } catch (RuntimeException e) {
            feedReactionDeltaRedisRepository.touchAll(feedIds);
            throw e;
        } finally {
            feedReactionDeltaRedisRepository.unlock(lockToken);
        }
    }

    private void reconcile(List<UUID> feedIds) {
        FeedCounts likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        FeedCounts commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);
        feedReactionDeltaRedisRepository.findAllByFeedIdIn(feedIds).forEach(delta -> feedRepository.updateReactionCounts(
                delta.feedId(),
                likeCounts.countOf(delta.feedId()) - delta.likeCount(),
                commentCounts.countOf(delta.feedId()) - delta.commentCount()));
    }

    private String waitForLock() {
        for (int attempt = 0; attempt < LOCK_ATTEMPTS; attempt++) {
            String lockToken = feedReactionDeltaRedisRepository.lock().orElse(null);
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
