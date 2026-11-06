package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedFanOutOutbox;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.repository.FeedTimelineRedisRepository;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.domain.social.follow.UnfollowedEvent;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.infra.sqs.FeedFanOutQueue;
import java.time.Instant;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 타임라인 이벤트 서비스")
class FeedTimelineEventServiceTest {

    @Mock FeedTimelineRedisRepository feedTimelineRedisRepository;
    @Mock FeedRepository feedRepository;
    @Mock FollowRepository followRepository;
    @Mock FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    @Mock FeedFanOutQueue feedFanOutQueue;
    @Spy TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));
    @InjectMocks FeedTimelineEventService feedTimelineEventService;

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
    @DisplayName("새 피드를 타임라인에 넣을 때")
    class FanOut {

        @Test
        @DisplayName("공개 피드는 작성자와 팔로워 전원의 타임라인에 작성 시각 순으로 넣는다")
        void pushesPublicFeedToAuthorAndFollowers() {
            Feed feed = savedFeed(FeedVisibility.PUBLIC);
            given(followRepository.findFollowerIdsByFolloweeId(author)).willReturn(List.of(follower));

            feedTimelineEventService.fanOut(feed.getId());

            verify(feedTimelineRedisRepository).pushToAll(
                    List.of(author, follower), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
        }

        @Test
        @DisplayName("비공개 피드는 팔로워를 읽지 않고 작성자 타임라인에만 넣는다")
        void pushesPrivateFeedOnlyToAuthor() {
            Feed feed = savedFeed(FeedVisibility.PRIVATE);

            feedTimelineEventService.fanOut(feed.getId());

            verify(feedTimelineRedisRepository).pushToAll(
                    List.of(author), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
            verify(followRepository, never()).findFollowerIdsByFolloweeId(any());
        }

        @Test
        @DisplayName("그사이 지워진 피드는 넣지 않는다")
        void skipsDeletedFeed() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            feedTimelineEventService.fanOut(feedId);

            verify(feedTimelineRedisRepository, never()).pushToAll(any(), any());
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

            feedTimelineEventService.relayFanOut(new FeedCreatedEvent(feedId));

            verify(feedFanOutOutboxRepository).deleteByFeedId(feedId);
            verify(feedFanOutQueue).send(feedId);
            verify(feedTimelineRedisRepository, never()).pushToAll(any(), any());
        }

        @Test
        @DisplayName("큐가 없으면 같은 프로세스에서 바로 타임라인에 넣는다")
        void fansOutInProcessWithoutQueue() {
            Feed feed = savedFeed(FeedVisibility.PRIVATE);
            given(feedFanOutQueue.isEnabled()).willReturn(false);

            feedTimelineEventService.relayFanOut(new FeedCreatedEvent(feed.getId()));

            verify(feedFanOutOutboxRepository).deleteByFeedId(feed.getId());
            verify(feedTimelineRedisRepository).pushToAll(List.of(author), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
        }

        @Test
        @DisplayName("큐로 보내지 못하면 아웃박스를 지우지 않아 재전송이 다시 보낸다")
        void keepsOutboxWhenSendFails() {
            UUID feedId = UUID.randomUUID();
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willThrow(new IllegalStateException("sqs down")).given(feedFanOutQueue).send(feedId);

            assertThatThrownBy(() -> feedTimelineEventService.relayFanOut(new FeedCreatedEvent(feedId)))
                    .isInstanceOf(IllegalStateException.class);

            verify(feedFanOutOutboxRepository, never()).deleteByFeedId(any());
        }

        @Test
        @DisplayName("10초 넘게 남은 아웃박스는 다시 보내고 지운다")
        void relaysLeftOutboxes() {
            FeedFanOutOutbox left = outboxWithId();
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(any(), any())).willReturn(List.of(left));
            given(feedFanOutQueue.isEnabled()).willReturn(true);

            feedTimelineEventService.relayLeftFanOuts();

            verify(feedFanOutQueue).send(left.getFeedId());
            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(left.getId()));
        }

        @Test
        @DisplayName("재전송 중 하나가 실패하면 그 앞까지 보낸 것만 지우고 나머지는 남긴다")
        void deletesOnlyRelayedOnFailure() {
            FeedFanOutOutbox sent = outboxWithId();
            FeedFanOutOutbox failed = outboxWithId();
            given(feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(any(), any())).willReturn(List.of(sent, failed));
            given(feedFanOutQueue.isEnabled()).willReturn(true);
            willAnswer(invocation -> {
                if (failed.getFeedId().equals(invocation.getArgument(0))) {
                    throw new IllegalStateException("sqs down");
                }
                return null;
            }).given(feedFanOutQueue).send(any());

            assertThatThrownBy(() -> feedTimelineEventService.relayLeftFanOuts()).isInstanceOf(IllegalStateException.class);

            verify(feedFanOutOutboxRepository).deleteAllByIdInBatch(List.of(sent.getId()));
        }

        private FeedFanOutOutbox outboxWithId() {
            FeedFanOutOutbox outbox = new FeedFanOutOutbox(UUID.randomUUID());
            ReflectionTestUtils.setField(outbox, "id", UUID.randomUUID());
            return outbox;
        }
    }

    @Nested
    @DisplayName("팔로우 관계가 바뀌었을 때")
    class ResetFollowerTimeline {

        @Test
        @DisplayName("팔로우한 사람의 타임라인을 지워 다음 조회 때 새 팔로잉의 피드까지 다시 채운다")
        void deletesFollowerTimeline() {
            feedTimelineEventService.resetFollowerTimeline(new FollowedEvent(new Follow(follower, author)));

            verify(feedTimelineRedisRepository).deleteByUserId(follower);
        }

        @Test
        @DisplayName("팔로우를 끊으면 끊은 사람의 타임라인을 지워 상대 피드가 빠진 채로 다시 채운다")
        void deletesFollowerTimelineOnUnfollow() {
            feedTimelineEventService.resetFollowerTimeline(new UnfollowedEvent(follower, author));

            verify(feedTimelineRedisRepository).deleteByUserId(follower);
        }
    }
}
