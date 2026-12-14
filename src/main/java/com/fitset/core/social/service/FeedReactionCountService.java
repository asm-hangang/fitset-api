package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.store.FeedReactionCountStore;
import com.fitset.core.social.store.FeedReactionCountStore.Batch;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedReactionCountService {

    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedReactionCountStore feedReactionCountStore;

    private final TransactionTemplate transactionTemplate;

    public FeedReactionCounts readAll(List<UUID> feedIds) {
        FeedReactionCounts cachedCounts;
        try {
            cachedCounts = FeedReactionCounts.of(feedReactionCountStore.findAllByFeedIdIn(feedIds), List.of());
        } catch (DataAccessException e) {
            log.warn("피드 반응 수 캐시를 읽지 못해 원본을 집계한다. {}", e.getMessage());
            return FeedReactionCounts.of(List.of(), countReactions(feedIds));
        }
        List<UUID> missingFeedIds = cachedCounts.missingFeedIdsAmong(feedIds);
        if (missingFeedIds.isEmpty()) {
            return cachedCounts;
        }
        List<FeedReactionCount> persistedCounts = feedRepository.findReactionCountsByIdIn(missingFeedIds);
        try {
            feedReactionCountStore.saveAllIfAbsent(persistedCounts);
        } catch (DataAccessException e) {
            log.warn("피드 반응 수 캐시를 채우지 못했다. {}", e.getMessage());
        }

        return cachedCounts.mergedWith(persistedCounts);
    }

    public void addDelta(UUID feedId, FeedReaction reaction, long delta) {
        if (feedReactionCountStore.addIfCached(feedId, reaction, delta)) {
            return;
        }
        feedRepository.findReactionCountsByIdIn(List.of(feedId)).stream()
                .findFirst()
                .ifPresent(persistedCount -> feedReactionCountStore.add(persistedCount, reaction, delta));
    }

    @Transactional(propagation = Propagation.NEVER)
    public void flushReactionCounts() {
        feedReactionCountStore.beginFlush().ifPresent(batch -> applyBatch(batch, this::persist));
    }

    @Transactional(propagation = Propagation.NEVER)
    public void reconcileReactionCounts(boolean all) {
        if (all) {
            List<UUID> reactedFeedIds = collectReactedFeedIds();
            feedReactionCountStore.touchAll(reactedFeedIds);
        }

        boolean more;
        do {
            more = applyBatch(feedReactionCountStore.beginReconcile(), this::reconcile);
        } while (more);
    }

    private void persist(List<FeedReactionCount> counts) {
        counts.forEach(
                count -> feedRepository.updateReactionCounts(count.feedId(), count.likeCount(), count.commentCount()));
    }

    private <T> boolean applyBatch(Batch<T> batch, Consumer<List<T>> apply) {
        try (batch) {
            if (batch.items().isEmpty()) {
                batch.complete();
                return false;
            }
            transactionTemplate.executeWithoutResult(status -> {
                apply.accept(batch.items());
                batch.verifyOwnership();
            });
            batch.complete();
            return true;
        }
    }

    private List<UUID> collectReactedFeedIds() {
        return Stream.of(
                        feedLikeRepository.findDistinctFeedIds(),
                        feedCommentRepository.findDistinctFeedIds(),
                        feedRepository.findIdsWithReactionCounts())
                .flatMap(List::stream)
                .distinct()
                .toList();
    }

    private void reconcile(List<UUID> feedIds) {
        persist(countReactions(feedIds));
    }

    private List<FeedReactionCount> countReactions(List<UUID> feedIds) {
        FeedCounts likeCounts = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(feedIds));
        FeedCounts commentCounts = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(feedIds));
        return feedIds.stream()
                .map(feedId -> new FeedReactionCount(feedId, likeCounts.countOf(feedId), commentCounts.countOf(feedId)))
                .toList();
    }
}
