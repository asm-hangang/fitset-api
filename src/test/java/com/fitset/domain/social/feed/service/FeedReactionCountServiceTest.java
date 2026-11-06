package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedCount;
import com.fitset.domain.social.feed.domain.FeedCounts;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedReactionCountsFlushedEvent;
import com.fitset.domain.social.feed.domain.FeedReactionFlush;
import com.fitset.domain.social.feed.domain.FeedReactionFlushBatch;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.repository.FeedReactionFlushRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 반응 수 서비스")
class FeedReactionCountServiceTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;
    @Mock FeedReactionFlushRepository feedReactionFlushRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Spy TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));
    @InjectMocks FeedReactionCountService feedReactionCountService;

    private final UUID feed = UUID.randomUUID();

    @Test
    @DisplayName("좋아요·댓글이 커밋되면 피드 행을 고치지 않고 Redis 에 증감만 쌓는다")
    void addsDeltaOnly() {
        feedReactionCountService.addDelta(new FeedReactionChangedEvent(feed, FeedReaction.LIKE, 1));

        verify(feedReactionDeltaRedisRepository).add(feed, FeedReaction.LIKE, 1);
    }

    @Nested
    @DisplayName("반영할 때")
    class Flush {

        private final UUID batchId = UUID.randomUUID();

        @Test
        @DisplayName("락을 잡고, 처음 보는 묶음이면 묶음 id 를 남기고 피드마다 증감을 컬럼에 더한 뒤 정리 이벤트를 발행한다")
        void appliesNewBatchOnce() {
            UUID other = UUID.randomUUID();
            given(feedReactionDeltaRedisRepository.lock()).willReturn(Optional.of("lock"));
            given(feedReactionDeltaRedisRepository.startFlush(any())).willReturn(Optional.of(new FeedReactionFlushBatch(batchId,
                    List.of(new FeedReactionCount(feed, 3, -1), new FeedReactionCount(other, 1, 0)))));
            given(feedReactionFlushRepository.existsByBatchId(batchId)).willReturn(false);

            feedReactionCountService.flushReactionCounts();

            verify(feedReactionFlushRepository).save(any(FeedReactionFlush.class));
            verify(feedRepository).addReactionCounts(feed, 3, -1);
            verify(feedRepository).addReactionCounts(other, 1, 0);
            verify(eventPublisher).publishEvent(new FeedReactionCountsFlushedEvent("lock"));
        }

        @Test
        @DisplayName("이미 반영한 묶음이면(커밋 뒤 정리만 실패) 다시 더하지 않고 정리만 한다")
        void skipsAlreadyAppliedBatch() {
            given(feedReactionDeltaRedisRepository.lock()).willReturn(Optional.of("lock"));
            given(feedReactionDeltaRedisRepository.startFlush(any())).willReturn(Optional.of(new FeedReactionFlushBatch(batchId,
                    List.of(new FeedReactionCount(feed, 3, 0)))));
            given(feedReactionFlushRepository.existsByBatchId(batchId)).willReturn(true);

            feedReactionCountService.flushReactionCounts();

            verify(feedRepository, never()).addReactionCounts(any(), anyLong(), anyLong());
            verify(eventPublisher).publishEvent(new FeedReactionCountsFlushedEvent("lock"));
        }

        @Test
        @DisplayName("다른 반영·보정이 락을 쥐고 있으면 이번 반영은 건너뛴다")
        void skipsWhenLocked() {
            given(feedReactionDeltaRedisRepository.lock()).willReturn(Optional.empty());

            feedReactionCountService.flushReactionCounts();

            verify(feedReactionDeltaRedisRepository, never()).startFlush(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("반영이 커밋되면 반영 중 증감을 지우고 락을 풀며, 롤백되면 락만 푼다")
        void finishesOrReleases() {
            feedReactionCountService.finishFlush(new FeedReactionCountsFlushedEvent("lock"));
            feedReactionCountService.releaseFlushLock(new FeedReactionCountsFlushedEvent("lock2"));

            verify(feedReactionDeltaRedisRepository).finishFlush();
            verify(feedReactionDeltaRedisRepository).unlock("lock");
            verify(feedReactionDeltaRedisRepository).unlock("lock2");
        }
    }

    @Test
    @DisplayName("보정은 반응이 있던 피드를 원본으로 다시 세고, 아직 반영 안 된 증감을 빼서 컬럼에 쓴다")
    void reconcilesTouchedFeedsWithSourceMinusPending() {
        given(feedReactionDeltaRedisRepository.popTouched(anyInt())).willReturn(List.of(feed), List.of());
        given(feedReactionDeltaRedisRepository.lock()).willReturn(Optional.of("lock"));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willReturn(new FeedCounts(List.of(new FeedCount(feed, 10))));
        given(feedCommentRepository.countAllByFeedIdIn(List.of(feed))).willReturn(new FeedCounts(List.of(new FeedCount(feed, 4))));
        given(feedReactionDeltaRedisRepository.findAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedReactionCount(feed, 2, 1)));

        feedReactionCountService.reconcileReactionCounts(false);

        verify(feedRepository).updateReactionCounts(feed, 8, 3);
        verify(feedReactionDeltaRedisRepository).unlock("lock");
    }

    @Test
    @DisplayName("보정에 실패한 피드는 다시 보정 대상으로 돌려놓는다")
    void restoresTouchedOnFailure() {
        given(feedReactionDeltaRedisRepository.popTouched(anyInt())).willReturn(List.of(feed));
        given(feedReactionDeltaRedisRepository.lock()).willReturn(Optional.of("lock"));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> feedReactionCountService.reconcileReactionCounts(false)).isInstanceOf(IllegalStateException.class);

        verify(feedReactionDeltaRedisRepository).touchAll(List.of(feed));
        verify(feedReactionDeltaRedisRepository).unlock("lock");
    }
}
