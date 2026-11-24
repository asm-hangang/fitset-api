package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutDeletedEvent;
import com.fitset.domain.training.workout.domain.WorkoutRecordedEvent;
import com.fitset.domain.training.workout.domain.WorkoutShare;
import com.fitset.domain.training.workout.domain.WorkoutUpdatedEvent;
import com.fitset.fixture.social.FeedFixture;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 기록 이벤트 서비스")
class FeedWorkoutEventServiceTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks FeedWorkoutEventService feedWorkoutEventService;

    private final Workout workout = FeedFixture.benchWorkout(UUID.randomUUID());

    @Nested
    @DisplayName("기록이 저장됐을 때")
    class CreateFeed {

        private final UUID feedId = UUID.randomUUID();

        private void feedSaved() {
            given(feedRepository.save(any())).willAnswer(invocation -> {
                Feed feed = invocation.getArgument(0);
                ReflectionTestUtils.setField(feed, "id", feedId);
                return feed;
            });
        }

        @Test
        @DisplayName("공유 내용대로 피드를 만든다")
        void createsFeedFromShare() {
            feedSaved();

            feedWorkoutEventService.createFeed(
                    new WorkoutRecordedEvent(workout, new WorkoutShare("오운완", false, true, null)));

            ArgumentCaptor<Feed> captor = ArgumentCaptor.forClass(Feed.class);
            verify(feedRepository).save(captor.capture());
            Feed feed = captor.getValue();
            assertThat(feed.getWorkoutId()).isEqualTo(workout.getId());
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
            assertThat(feed.getSharing().isHideHeartRate()).isTrue();
        }

        @Test
        @DisplayName("같은 트랜잭션에 fan-out 아웃박스를 남기고 피드 생성 이벤트를 발행한다")
        void savesOutboxAndPublishesFeedCreated() {
            feedSaved();

            feedWorkoutEventService.createFeed(
                    new WorkoutRecordedEvent(workout, new WorkoutShare(null, true, null, null)));

            verify(feedFanOutOutboxRepository).save(argThat(outbox -> outbox.getFeedId().equals(feedId)));
            verify(eventPublisher).publishEvent(new FeedCreatedEvent(feedId));
        }
    }

    @Nested
    @DisplayName("기록이 수정됐을 때")
    class NotifyFeedChanged {

        @Test
        @DisplayName("피드가 있으면 그 피드 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChangedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedWorkoutEventService.notifyFeedChanged(new WorkoutUpdatedEvent(workout.getId()));

            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 이벤트를 발행하지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedWorkoutEventService.notifyFeedChanged(new WorkoutUpdatedEvent(workout.getId()));

            verify(eventPublisher, never()).publishEvent(any());
        }
    }

    @Nested
    @DisplayName("기록이 삭제됐을 때")
    class DeleteFeed {

        @Test
        @DisplayName("피드가 있으면 피드를 지운다")
        void deletesFeedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedWorkoutEventService.deleteFeed(new WorkoutDeletedEvent(workout.getId()));

            verify(feedRepository).delete(feed);
        }

        @Test
        @DisplayName("삭제 예고 이벤트를 먼저 발행하고 댓글 좋아요·댓글·피드 좋아요를 지운 다음에 피드를 지우고 카드 캐시 무효화 이벤트를 발행한다")
        void deletesDependentsThenFeed() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedWorkoutEventService.deleteFeed(new WorkoutDeletedEvent(workout.getId()));

            InOrder order = inOrder(
                    eventPublisher, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 피드 삭제를 하지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedWorkoutEventService.deleteFeed(new WorkoutDeletedEvent(workout.getId()));

            verify(feedRepository, never()).delete(any());
        }
    }
}
