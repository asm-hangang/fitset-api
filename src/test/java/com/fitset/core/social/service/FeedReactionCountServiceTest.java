package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.store.RedisFeedReactionCountStore;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 반응 수 서비스")
class FeedReactionCountServiceTest {

    @Mock
    FeedRepository feedRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    RedisFeedReactionCountStore redisFeedReactionCountStore;

    @Spy
    TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));

    @InjectMocks
    FeedReactionCountService feedReactionCountService;

    private final UUID feed = UUID.randomUUID();

    @Nested
    @DisplayName("반응 수를 읽을 때")
    class ReadAll {

        private final UUID cachedFeedId = UUID.randomUUID();
        private final UUID missingFeedId = UUID.randomUUID();
        private final FeedReactionCount cachedCount = new FeedReactionCount(cachedFeedId, 3, 2);

        @Test
        @DisplayName("모두 캐시에 있으면 DB 를 읽지 않는다")
        void returnsCachedCountsWithoutDatabase() {
            given(redisFeedReactionCountStore.findAllByFeedIdIn(List.of(cachedFeedId)))
                    .willReturn(List.of(cachedCount));

            FeedReactionCounts counts = feedReactionCountService.readAll(List.of(cachedFeedId));

            assertThat(counts.likeCountOf(cachedFeedId)).isEqualTo(3);
            assertThat(counts.commentCountOf(cachedFeedId)).isEqualTo(2);
            verify(feedRepository, never()).findReactionCountsByIdIn(any());
        }

        @Test
        @DisplayName("캐시에 없는 피드만 DB 에서 읽어 캐시에 채운다")
        void loadsOnlyMissingCountsAndCachesThem() {
            List<UUID> feedIds = List.of(cachedFeedId, missingFeedId);
            FeedReactionCount persistedCount = new FeedReactionCount(missingFeedId, 5, 1);
            given(redisFeedReactionCountStore.findAllByFeedIdIn(feedIds)).willReturn(List.of(cachedCount));
            given(feedRepository.findReactionCountsByIdIn(List.of(missingFeedId)))
                    .willReturn(List.of(persistedCount));

            FeedReactionCounts counts = feedReactionCountService.readAll(feedIds);

            assertThat(counts.likeCountOf(cachedFeedId)).isEqualTo(3);
            assertThat(counts.likeCountOf(missingFeedId)).isEqualTo(5);
            assertThat(counts.commentCountOf(missingFeedId)).isEqualTo(1);
            verify(redisFeedReactionCountStore).saveAllIfAbsent(List.of(persistedCount));
        }
    }

    @Test
    @DisplayName("캐시에서 증감하면 DB의 집계 컬럼을 읽지 않는다")
    void skipsDatabaseOnHit() {
        given(redisFeedReactionCountStore.addIfCached(feed, FeedReaction.LIKE, 1))
                .willReturn(true);
        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, 1);
        verify(feedRepository, never()).findReactionCountsByIdIn(any());
        verify(redisFeedReactionCountStore, never()).add(any(), any(), anyLong());
    }

    @Test
    @DisplayName("좋아요·댓글이 커밋되면 피드 행을 고치지 않고, 컬럼 값을 밑수로 Redis 의 수에 증감을 더한다")
    void addsDeltaToCachedCount() {
        FeedReactionCount persistedCount = new FeedReactionCount(feed, 10, 3);
        given(feedRepository.findReactionCountsByIdIn(List.of(feed))).willReturn(List.of(persistedCount));

        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, 1);

        verify(redisFeedReactionCountStore).add(persistedCount, FeedReaction.LIKE, 1);
        verify(feedRepository, never()).updateReactionCounts(any(), anyLong(), anyLong());
    }

    @Test
    @DisplayName("그사이 지워진 피드의 증감은 버린다")
    void ignoresDeltaOfDeletedFeed() {
        given(feedRepository.findReactionCountsByIdIn(List.of(feed))).willReturn(List.of());

        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, -1);

        verify(redisFeedReactionCountStore, never()).add(any(), any(), anyLong());
    }

    @Nested
    @DisplayName("반영할 때")
    class Flush {

        @Test
        @DisplayName("락을 잡고, 수가 바뀐 피드마다 Redis 의 수로 컬럼을 덮어쓴 뒤 반영 목록을 정리한다")
        void overwritesColumnsWithCachedCounts() {
            UUID other = UUID.randomUUID();
            given(redisFeedReactionCountStore.lock()).willReturn(Optional.of("lock"));
            given(redisFeedReactionCountStore.startFlush())
                    .willReturn(List.of(new FeedReactionCount(feed, 13, 2), new FeedReactionCount(other, 1, 0)));

            feedReactionCountService.flushReactionCounts();

            verify(feedRepository).updateReactionCounts(feed, 13, 2);
            verify(feedRepository).updateReactionCounts(other, 1, 0);
            verify(redisFeedReactionCountStore).finishFlush("lock");
        }

        @Test
        @DisplayName("다른 반영·보정이 락을 쥐고 있으면 이번 반영은 건너뛴다")
        void skipsWhenLocked() {
            given(redisFeedReactionCountStore.lock()).willReturn(Optional.empty());

            feedReactionCountService.flushReactionCounts();

            verify(redisFeedReactionCountStore, never()).startFlush();
            verify(redisFeedReactionCountStore, never()).finishFlush(any());
        }

        @Test
        @DisplayName("목록 조회가 실패하면 대상을 지우지 않고 락만 해제한다")
        void releasesAfterReadFailure() {
            given(redisFeedReactionCountStore.lock()).willReturn(Optional.of("lock"));
            given(redisFeedReactionCountStore.startFlush()).willThrow(new IllegalStateException());
            assertThatThrownBy(feedReactionCountService::flushReactionCounts).isInstanceOf(IllegalStateException.class);
            verify(redisFeedReactionCountStore, never()).finishFlush(any());
            verify(redisFeedReactionCountStore).unlock("lock");
        }

        @Test
        @DisplayName("커밋 실패 시 반영 목록을 남기고 락을 해제한다")
        void releasesAfterCommitFailure() {
            given(redisFeedReactionCountStore.lock()).willReturn(Optional.of("lock"));
            var manager = transactionTemplate.getTransactionManager();
            org.mockito.Mockito.doThrow(new IllegalStateException())
                    .when(manager)
                    .commit(any());
            assertThatThrownBy(feedReactionCountService::flushReactionCounts).isInstanceOf(IllegalStateException.class);
            verify(redisFeedReactionCountStore, never()).finishFlush(any());
            verify(redisFeedReactionCountStore).unlock("lock");
        }
    }

    @Test
    @DisplayName("보정은 반응이 있던 피드를 원본으로 다시 세어 컬럼에 쓰고, 캐시의 수를 지워 컬럼에서 다시 읽게 한다")
    void reconcilesTouchedFeedsWithSource() {
        given(redisFeedReactionCountStore.claimTouched(any(), anyInt())).willReturn(List.of(feed), List.of());
        given(redisFeedReactionCountStore.lock()).willReturn(Optional.of("lock"));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedCount(feed, 10)));
        given(feedCommentRepository.countAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedCount(feed, 4)));

        feedReactionCountService.reconcileReactionCounts(false);

        verify(feedRepository).updateReactionCounts(feed, 10, 4);
        verify(redisFeedReactionCountStore).finishReconcile("lock", List.of(feed));
        verify(redisFeedReactionCountStore, org.mockito.Mockito.times(2)).unlock("lock");
    }

    @Test
    @DisplayName("보정에 실패한 피드는 다시 보정 대상으로 돌려놓는다")
    void restoresTouchedOnFailure() {
        given(redisFeedReactionCountStore.claimTouched(any(), anyInt())).willReturn(List.of(feed));
        given(redisFeedReactionCountStore.lock()).willReturn(Optional.of("lock"));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> feedReactionCountService.reconcileReactionCounts(false))
                .isInstanceOf(IllegalStateException.class);

        verify(redisFeedReactionCountStore, never()).finishReconcile(any(), any());
        verify(redisFeedReactionCountStore).unlock("lock");
    }
}
