package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import com.fitset.core.social.store.FeedReactionCountStore;
import com.fitset.core.social.store.FeedReactionCountStore.Batch;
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
import org.springframework.dao.QueryTimeoutException;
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
    FeedReactionCountStore feedReactionCountStore;

    @Spy
    TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));

    @InjectMocks
    FeedReactionCountService feedReactionCountService;

    private final UUID feed = UUID.randomUUID();

    @Nested
    @DisplayName("반응 수를 읽을 때")
    class ReadAll {

        @Test
        @DisplayName("Redis 조회가 실패하면 좋아요와 댓글 원본을 일괄 집계한다")
        void countsFromSourceOnCacheFailure() {
            var ids = List.of(feed);
            given(feedReactionCountStore.findAllByFeedIdIn(ids)).willThrow(new QueryTimeoutException("timeout"));
            given(feedLikeRepository.countAllByFeedIdIn(ids)).willReturn(List.of(new FeedCount(feed, 2)));
            given(feedCommentRepository.countAllByFeedIdIn(ids)).willReturn(List.of(new FeedCount(feed, 3)));

            FeedReactionCounts counts = feedReactionCountService.readAll(ids);

            assertThat(counts.likeCountOf(feed)).isEqualTo(2);
            assertThat(counts.commentCountOf(feed)).isEqualTo(3);
            verify(feedReactionCountStore, never()).saveAllIfAbsent(any());
        }

        @Test
        @DisplayName("캐시를 채우지 못해도 이미 읽은 값을 반환한다")
        void returnsCountsWhenCacheWriteFails() {
            var ids = List.of(feed);
            given(feedRepository.findReactionCountsByIdIn(ids)).willReturn(List.of(new FeedReactionCount(feed, 3, 2)));
            org.mockito.Mockito.doThrow(new QueryTimeoutException("timeout"))
                    .when(feedReactionCountStore)
                    .saveAllIfAbsent(any());

            assertThat(feedReactionCountService.readAll(ids).likeCountOf(feed)).isEqualTo(3);
        }

        private final UUID cachedFeedId = UUID.randomUUID();
        private final UUID missingFeedId = UUID.randomUUID();
        private final FeedReactionCount cachedCount = new FeedReactionCount(cachedFeedId, 3, 2);

        @Test
        @DisplayName("모두 캐시에 있으면 DB 를 읽지 않는다")
        void returnsCachedCountsWithoutDatabase() {
            given(feedReactionCountStore.findAllByFeedIdIn(List.of(cachedFeedId)))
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
            given(feedReactionCountStore.findAllByFeedIdIn(feedIds)).willReturn(List.of(cachedCount));
            given(feedRepository.findReactionCountsByIdIn(List.of(missingFeedId)))
                    .willReturn(List.of(persistedCount));

            FeedReactionCounts counts = feedReactionCountService.readAll(feedIds);

            assertThat(counts.likeCountOf(cachedFeedId)).isEqualTo(3);
            assertThat(counts.likeCountOf(missingFeedId)).isEqualTo(5);
            assertThat(counts.commentCountOf(missingFeedId)).isEqualTo(1);
            verify(feedReactionCountStore).saveAllIfAbsent(List.of(persistedCount));
        }
    }

    @Test
    @DisplayName("캐시에서 증감하면 DB의 집계 컬럼을 읽지 않는다")
    void skipsDatabaseOnHit() {
        given(feedReactionCountStore.addIfCached(feed, FeedReaction.LIKE, 1)).willReturn(true);
        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, 1);
        verify(feedRepository, never()).findReactionCountsByIdIn(any());
        verify(feedReactionCountStore, never()).add(any(), any(), anyLong());
    }

    @Test
    @DisplayName("좋아요·댓글이 커밋되면 피드 행을 고치지 않고, 컬럼 값을 밑수로 Redis 의 수에 증감을 더한다")
    void addsDeltaToCachedCount() {
        FeedReactionCount persistedCount = new FeedReactionCount(feed, 10, 3);
        given(feedRepository.findReactionCountsByIdIn(List.of(feed))).willReturn(List.of(persistedCount));

        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, 1);

        verify(feedReactionCountStore).add(persistedCount, FeedReaction.LIKE, 1);
        verify(feedRepository, never()).updateReactionCounts(any(), anyLong(), anyLong());
    }

    @Test
    @DisplayName("그사이 지워진 피드의 증감은 버린다")
    void ignoresDeltaOfDeletedFeed() {
        given(feedRepository.findReactionCountsByIdIn(List.of(feed))).willReturn(List.of());

        feedReactionCountService.addDelta(feed, FeedReaction.LIKE, -1);

        verify(feedReactionCountStore, never()).add(any(), any(), anyLong());
    }

    @Mock
    Batch<FeedReactionCount> flush;

    @Mock
    Batch<UUID> reconcile;

    @Mock
    Batch<UUID> empty;

    @Nested
    @DisplayName("반영할 때")
    class Flush {
        private void pending() {
            given(feedReactionCountStore.beginFlush()).willReturn(Optional.of(flush));
            given(flush.items()).willReturn(List.of(new FeedReactionCount(feed, 13, 2)));
        }

        @Test
        @DisplayName("DB 반영과 소유권 확인 후 커밋하고 작업을 완료한다")
        void completesAfterCommit() {
            pending();
            feedReactionCountService.flushReactionCounts();
            var manager = transactionTemplate.getTransactionManager();
            var order = org.mockito.Mockito.inOrder(feedRepository, flush, manager);
            order.verify(feedRepository).updateReactionCounts(feed, 13, 2);
            order.verify(flush).verifyOwnership();
            order.verify(manager).commit(any());
            order.verify(flush).complete();
            order.verify(flush).close();
        }

        @Test
        @DisplayName("다른 작업이 실행 중이면 건너뛴다")
        void skipsWhenBusy() {
            given(feedReactionCountStore.beginFlush()).willReturn(Optional.empty());
            feedReactionCountService.flushReactionCounts();
            verify(feedRepository, never()).updateReactionCounts(any(), anyLong(), anyLong());
        }

        @Test
        @DisplayName("소유권을 잃으면 DB를 롤백하고 작업을 남긴다")
        void rollsBackAfterExpiry() {
            pending();
            org.mockito.Mockito.doThrow(new IllegalStateException()).when(flush).verifyOwnership();
            assertThatThrownBy(feedReactionCountService::flushReactionCounts).isInstanceOf(IllegalStateException.class);
            verify(transactionTemplate.getTransactionManager()).rollback(any());
            verify(flush, never()).complete();
            verify(flush).close();
        }

        @Test
        @DisplayName("커밋 실패 시 반영 목록을 남기고 작업을 닫는다")
        void releasesAfterCommitFailure() {
            var manager = transactionTemplate.getTransactionManager();
            pending();
            org.mockito.Mockito.doThrow(new IllegalStateException())
                    .when(manager)
                    .commit(any());
            assertThatThrownBy(feedReactionCountService::flushReactionCounts).isInstanceOf(IllegalStateException.class);
            verify(flush, never()).complete();
            verify(flush).close();
        }
    }

    @Test
    @DisplayName("보정은 변경된 피드의 원본을 집계해 저장한다")
    void reconcilesTouchedFeedsWithSource() {
        given(feedReactionCountStore.beginReconcile()).willReturn(reconcile, empty);
        given(reconcile.items()).willReturn(List.of(feed));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedCount(feed, 10)));
        given(feedCommentRepository.countAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedCount(feed, 4)));
        feedReactionCountService.reconcileReactionCounts(false);
        verify(feedRepository).updateReactionCounts(feed, 10, 4);
        verify(reconcile).complete();
        verify(reconcile).close();
        verify(empty).close();
    }

    @Test
    @DisplayName("보정에 실패하면 작업을 완료하지 않고 닫는다")
    void restoresTouchedOnFailure() {
        given(feedReactionCountStore.beginReconcile()).willReturn(reconcile);
        given(reconcile.items()).willReturn(List.of(feed));
        given(feedLikeRepository.countAllByFeedIdIn(List.of(feed))).willThrow(new IllegalStateException());
        assertThatThrownBy(() -> feedReactionCountService.reconcileReactionCounts(false))
                .isInstanceOf(IllegalStateException.class);
        verify(reconcile, never()).complete();
        verify(reconcile).close();
    }
}
