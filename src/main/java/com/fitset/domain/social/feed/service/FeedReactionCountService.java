package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedCounts;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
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
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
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

    @TransactionalEventListener
    public void addDelta(FeedReactionChangedEvent event) {
        feedReactionDeltaRedisRepository.add(event.feedId(), event.reaction(), event.delta());
    }

    @Transactional
    public void flushReactionCounts() {
        feedReactionDeltaRedisRepository.lock().ifPresent(lockToken -> {
            feedReactionDeltaRedisRepository.startFlush(UUID.randomUUID()).ifPresent(this::applyOnce);
            eventPublisher.publishEvent(new FeedReactionCountsFlushedEvent(lockToken));
        });
    }

    @TransactionalEventListener
    public void finishFlush(FeedReactionCountsFlushedEvent event) {
        feedReactionDeltaRedisRepository.finishFlush();
        feedReactionDeltaRedisRepository.unlock(event.lockToken());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void releaseFlushLock(FeedReactionCountsFlushedEvent event) {
        feedReactionDeltaRedisRepository.unlock(event.lockToken());
    }

    public void reconcileReactionCounts(boolean all) {
        if (all) {
            feedReactionDeltaRedisRepository.touchAll(reactedFeedIds());
        }
        for (List<UUID> feedIds = feedReactionDeltaRedisRepository.popTouched(RECONCILE_CHUNK_SIZE);
                !feedIds.isEmpty();
                feedIds = feedReactionDeltaRedisRepository.popTouched(RECONCILE_CHUNK_SIZE)) {
            reconcileLocked(feedIds);
        }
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
            Optional<String> lockToken = feedReactionDeltaRedisRepository.lock();
            if (lockToken.isPresent()) {
                return lockToken.get();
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

    private List<UUID> reactedFeedIds() {
        return Stream.of(
                        feedLikeRepository.findDistinctFeedIds(),
                        feedCommentRepository.findDistinctFeedIds(),
                        feedRepository.findIdsWithReactionCounts())
                .flatMap(List::stream)
                .distinct()
                .toList();
    }
}
