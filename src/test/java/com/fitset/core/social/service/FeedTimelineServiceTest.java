package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.cache.RedisFeedTimelineCache;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.infra.FeedFanOutQueue;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.common.PageQuery;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 타임라인 서비스")
class FeedTimelineServiceTest {

    @Mock
    RedisFeedTimelineCache redisFeedTimelineCache;

    @Mock
    FeedRepository feedRepository;

    @Mock
    FollowRepository followRepository;

    @Mock
    FeedFanOutOutboxRepository feedFanOutOutboxRepository;

    @Mock
    FeedFanOutQueue feedFanOutQueue;

    @Spy
    TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));

    @Spy
    Clock clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);

    @Spy
    SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    FeedFanOutService feedFanOutService;

    @InjectMocks
    FeedTimelineService feedTimelineService;

    private final UUID author = UUID.randomUUID();
    private final UUID follower = UUID.randomUUID();

    private Feed savedFeed(FeedVisibility visibility) {
        Feed feed = FeedFixture.benchFeed(author, visibility, false);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(feed, "createdAt", Instant.parse("2026-11-01T10:15:30.123456Z"));
        given(feedRepository.findById(feed.getId())).willReturn(Optional.of(feed));
        return feed;
    }

    @Nested
    @DisplayName("홈 타임라인을 읽을 때")
    class ReadHomeTimeline {
        @org.junit.jupiter.api.BeforeEach
        void configurePage() {
            org.mockito.Mockito.doCallRealMethod().when(redisFeedTimelineCache).findPage(any(), any(), any());
        }

        @Test
        @DisplayName("페이지 조회 실패 시 DB로 조회한다")
        void pageFailure() {
            given(redisFeedTimelineCache.isReady(viewer)).willReturn(true);
            given(redisFeedTimelineCache.findFeedIds(viewer, 0, 21))
                    .willThrow(new RedisConnectionFailureException("down"));
            assertFallback();
        }

        @Test
        @DisplayName("재구축 실패 시 DB로 조회한다")
        void rebuildFailure() {
            org.mockito.Mockito.doThrow(new RedisConnectionFailureException("down"))
                    .when(redisFeedTimelineCache)
                    .rebuild(any(), any());
            assertFallback();
        }

        private void assertFallback() {
            followingFollowee();
            given(feedRepository.findTimelineIdPage(any(), any(), any(), any())).willReturn(new SliceImpl<>(List.of()));
            assertThat(feedTimelineService
                            .readHomeTimeline(viewer, PageQuery.of(0, 20))
                            .feedIds())
                    .isEmpty();
            verify(feedRepository).findTimelineIdPage(any(), any(), any(), any());
        }

        private final UUID viewer = UUID.randomUUID();
        private final UUID followee = UUID.randomUUID();

        private void followingFollowee() {
            given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
        }

        @Test
        @DisplayName("타임라인이 준비돼 있으면 Redis 순서대로 읽고 DB 타임라인 쿼리를 쓰지 않는다")
        void readsReadyTimelineFromRedis() {
            UUID newer = UUID.randomUUID();
            UUID older = UUID.randomUUID();
            given(redisFeedTimelineCache.isReady(viewer)).willReturn(true);
            followingFollowee();
            given(redisFeedTimelineCache.findFeedIds(eq(viewer), eq(0L), anyInt()))
                    .willReturn(List.of(newer, older));
            given(feedRepository.findIdsByIdIn(List.of(newer, older))).willReturn(List.of(newer, older));

            HomeTimelineSlice slice = feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20));

            assertThat(slice.feedIds()).containsExactly(newer, older);
            assertThat(slice.authorIds()).containsExactlyInAnyOrder(viewer, followee);
            assertThat(slice.hasNext()).isFalse();
            verify(redisFeedTimelineCache).findFeedIds(viewer, 0, 21);
            verify(redisFeedTimelineCache, never()).rebuild(any(), any());
            verify(feedRepository, never()).findTimelineIdPage(any(), any(), any(), any());
        }

        @Test
        @DisplayName("타임라인이 없으면 DB 에서 읽은 최신 100개로 채운 뒤 Redis 에서 읽는다")
        void rebuildsMissingTimelineBeforeReading() {
            List<TimelineEntry> entries = List.of(new TimelineEntry(UUID.randomUUID(), clock.instant()));
            given(redisFeedTimelineCache.isReady(viewer)).willReturn(false);
            followingFollowee();
            given(feedRepository.findTimelineEntries(
                            viewer,
                            List.of(viewer, followee),
                            List.of(FeedVisibility.PUBLIC),
                            PageRequest.of(0, RedisFeedTimelineCache.CAPACITY)))
                    .willReturn(entries);

            feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20));

            InOrder order = inOrder(feedRepository, redisFeedTimelineCache);
            order.verify(feedRepository).findTimelineEntries(any(), any(), any(), any());
            order.verify(redisFeedTimelineCache).rebuild(viewer, entries);
            order.verify(redisFeedTimelineCache).findFeedIds(viewer, 0, 21);
            verify(feedRepository, never()).findTimelineIdPage(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Redis 에 닿지 않으면 DB 타임라인 쿼리로 읽는다")
        void readsDatabaseWhenRedisIsDown() {
            DataAccessException redisDown = new RedisConnectionFailureException("down");
            PageRequest firstPage = PageQuery.of(0, 20).toPageRequest();
            given(redisFeedTimelineCache.isReady(viewer)).willThrow(redisDown);
            followingFollowee();
            given(feedRepository.findTimelineIdPage(
                            viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), firstPage))
                    .willReturn(new SliceImpl<>(List.of(), firstPage, false));

            HomeTimelineSlice slice = feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 20));

            assertThat(slice.feedIds()).isEmpty();
            verify(redisFeedTimelineCache, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("타임라인 100개를 넘어서는 페이지는 Redis 를 보지 않고 DB 타임라인 쿼리로 읽는다")
        void readsPagesBeyondCapacityFromDatabase() {
            PageRequest fifthPage = PageQuery.of(4, 20).toPageRequest();
            followingFollowee();
            given(feedRepository.findTimelineIdPage(
                            viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), fifthPage))
                    .willReturn(new SliceImpl<>(List.of(), fifthPage, false));

            feedTimelineService.readHomeTimeline(viewer, PageQuery.of(4, 20));

            verify(redisFeedTimelineCache, never()).isReady(any());
            verify(redisFeedTimelineCache, never()).findFeedIds(any(), anyLong(), anyInt());
        }

        @Test
        @DisplayName("타임라인에 한 개 더 있으면 다음 페이지가 있다고 알리고 지워진 피드는 뺀다")
        void tellsHasNextAndExcludesDeletedFeed() {
            UUID kept = UUID.randomUUID();
            UUID deleted = UUID.randomUUID();
            given(redisFeedTimelineCache.isReady(viewer)).willReturn(true);
            followingFollowee();
            given(redisFeedTimelineCache.findFeedIds(viewer, 0, 3))
                    .willReturn(List.of(kept, deleted, UUID.randomUUID()));
            given(feedRepository.findIdsByIdIn(List.of(kept, deleted))).willReturn(List.of(kept));

            HomeTimelineSlice slice = feedTimelineService.readHomeTimeline(viewer, PageQuery.of(0, 2));

            assertThat(slice.feedIds()).containsExactly(kept);
            assertThat(slice.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("새 피드를 타임라인에 넣을 때")
    class FanOut {

        @Test
        @DisplayName("공개 피드는 작성자와 팔로워 전원의 타임라인에 작성 시각 순으로 넣는다")
        void pushesPublicFeedToAuthorAndFollowers() {
            Feed feed = savedFeed(FeedVisibility.PUBLIC);
            given(followRepository.findFollowerIdsByFolloweeId(author)).willReturn(List.of(follower));

            feedFanOutService.fanOut(feed.getId());

            verify(redisFeedTimelineCache)
                    .pushToAll(List.of(author, follower), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
        }

        @Test
        @DisplayName("비공개 피드는 팔로워를 읽지 않고 작성자 타임라인에만 넣는다")
        void pushesPrivateFeedOnlyToAuthor() {
            Feed feed = savedFeed(FeedVisibility.PRIVATE);

            feedFanOutService.fanOut(feed.getId());

            verify(redisFeedTimelineCache)
                    .pushToAll(List.of(author), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
            verify(followRepository, never()).findFollowerIdsByFolloweeId(any());
        }

        @Test
        @DisplayName("그사이 지워진 피드는 넣지 않는다")
        void skipsDeletedFeed() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            feedFanOutService.fanOut(feedId);

            verify(redisFeedTimelineCache, never()).pushToAll(any(), any());
        }
    }

    @Nested
    @DisplayName("아웃박스의 fan-out 을 보낼 때")
    class Relay {

        @Test
        @DisplayName("커밋 직후에는 아웃박스를 지우고 큐가 있으면 큐로 보낸다")
        void relaysToQueueAfterCommit() {
            UUID feedId = UUID.randomUUID();
            given(feedFanOutQueue.isEnabled()).willReturn(true);

            feedFanOutService.relayFanOut(feedId);

            verify(feedFanOutOutboxRepository).deleteByFeedId(feedId);
            verify(feedFanOutQueue).send(feedId);
            verify(redisFeedTimelineCache, never()).pushToAll(any(), any());
        }

        @Test
        @DisplayName("큐가 없으면 같은 프로세스에서 바로 타임라인에 넣는다")
        void fansOutInProcessWithoutQueue() {
            Feed feed = savedFeed(FeedVisibility.PRIVATE);
            given(feedFanOutQueue.isEnabled()).willReturn(false);

            feedFanOutService.relayFanOut(feed.getId());

            verify(feedFanOutOutboxRepository).deleteByFeedId(feed.getId());
            verify(redisFeedTimelineCache)
                    .pushToAll(List.of(author), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
        }

        @Test
        @DisplayName("큐로 보내지 못하면 아웃박스를 지우지 않아 재전송이 다시 보낸다")
        void keepsOutboxWhenSendFails() {
            UUID feedId = UUID.randomUUID();
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willThrow(new IllegalStateException("sqs down"))
                    .given(feedFanOutQueue)
                    .send(feedId);

            assertThatThrownBy(() -> feedFanOutService.relayFanOut(feedId)).isInstanceOf(IllegalStateException.class);

            verify(feedFanOutOutboxRepository, never()).deleteByFeedId(any());
        }

        @Test
        @DisplayName("10초 넘게 남은 아웃박스는 다시 보내고 지운다")
        void relaysLeftOutboxes() {
            FeedFanOutOutbox left = outboxWithId();
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(
                            eq(clock.instant().minusSeconds(10)), any()))
                    .willReturn(List.of(left));
            given(feedFanOutQueue.isEnabled()).willReturn(true);

            feedFanOutService.retryPendingFanOuts();

            verify(feedFanOutQueue).send(left.getFeedId());
            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(left.getId()));
        }

        @Test
        @DisplayName("재전송 중 하나가 실패하면 뒤의 작업까지 보내고 실패한 것만 남긴다")
        void deletesOnlyRelayedOnFailure() {
            FeedFanOutOutbox sent = outboxWithId();
            FeedFanOutOutbox failed = outboxWithId();
            FeedFanOutOutbox last = outboxWithId();
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(
                            eq(clock.instant().minusSeconds(10)), any()))
                    .willReturn(List.of(sent, failed, last));
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willAnswer(invocation -> {
                        if (failed.getFeedId().equals(invocation.getArgument(0))) {
                            throw new IllegalStateException("sqs down");
                        }
                        return null;
                    })
                    .given(feedFanOutQueue)
                    .send(any());

            assertThatThrownBy(() -> feedFanOutService.retryPendingFanOuts()).isInstanceOf(IllegalStateException.class);

            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(sent.getId(), last.getId()));
            assertThat(meterRegistry.counter("fitset.feed.outbox.retry.failure").count())
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("세 건 연속 전송에 실패하면 나머지는 다음 실행으로 미룬다")
        void stopsDuringQueueOutage() {
            var last = outboxWithId();
            var pending = List.of(outboxWithId(), outboxWithId(), outboxWithId(), last);
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(any(), any()))
                    .willReturn(pending);
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willThrow(new IllegalStateException("down")).given(feedFanOutQueue).send(any());

            assertThatThrownBy(feedFanOutService::retryPendingFanOuts).isInstanceOf(IllegalStateException.class);

            verify(feedFanOutQueue, never()).send(last.getFeedId());
            verify(feedFanOutOutboxRepository, never()).deleteAllByIdInBatch(any());
            assertThat(meterRegistry.counter("fitset.feed.outbox.retry.failure").count())
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("실패한 작업은 대기 기간에 건너뛰고 재시도 시각부터 다시 보낸다")
        void backsOffUntilDue() {
            var failed = outboxWithId();
            var next = outboxWithId();
            var now = clock.instant();
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(any(), any()))
                    .willReturn(List.of(failed))
                    .willReturn(List.of(failed, next))
                    .willReturn(List.of(failed));
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willThrow(new IllegalStateException("down"))
                    .willDoNothing()
                    .given(feedFanOutQueue)
                    .send(failed.getFeedId());

            assertThatThrownBy(feedFanOutService::retryPendingFanOuts).isInstanceOf(IllegalStateException.class);
            given(clock.instant()).willReturn(now.plusSeconds(59));
            feedFanOutService.retryPendingFanOuts();
            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(next.getId()));

            given(clock.instant()).willReturn(now.plusSeconds(60));
            feedFanOutService.retryPendingFanOuts();
            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(failed.getId()));
        }

        private FeedFanOutOutbox outboxWithId() {
            FeedFanOutOutbox outbox = new FeedFanOutOutbox(UUID.randomUUID());
            ReflectionTestUtils.setField(outbox, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(outbox, "createdAt", clock.instant().minusSeconds(120));
            return outbox;
        }
    }

    @Nested
    @DisplayName("팔로우 관계가 바뀌었을 때")
    class ResetFollowerTimeline {

        @Test
        @DisplayName("팔로우한 사람의 타임라인을 지워 다음 조회 때 새 팔로잉의 피드까지 다시 채운다")
        void deletesFollowerTimeline() {
            feedTimelineService.resetFollowerTimeline(new Follow(follower, author).getFollowerId());

            verify(redisFeedTimelineCache).deleteByUserId(follower);
        }

        @Test
        @DisplayName("팔로우를 끊으면 끊은 사람의 타임라인을 지워 상대 피드가 빠진 채로 다시 채운다")
        void deletesFollowerTimelineOnUnfollow() {
            feedTimelineService.resetFollowerTimeline(follower);

            verify(redisFeedTimelineCache).deleteByUserId(follower);
        }
    }
}
