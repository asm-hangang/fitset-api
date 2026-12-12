package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutShare;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 서비스")
class FeedServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    BlockService blockService;

    @Mock
    FeedFanOutOutboxRepository feedFanOutOutboxRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FeedService feedService;

    private final UUID viewer = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();
    private final Workout workout = FeedFixture.benchWorkout(author);

    @Nested
    @DisplayName("사용자 피드 ID 페이지를 조회할 때")
    class GetUserFeedIdPage {

        @Test
        @DisplayName("남의 피드는 공개 피드만 조회한다")
        void returnsPublicOnlyForOthers() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findIdPageByUserId(author, List.of(FeedVisibility.PUBLIC), pageable))
                    .willReturn(new SliceImpl<>(List.of(feedId), pageable, true));

            Slice<UUID> page = feedService.getUserFeedIdPage(viewer, author, PageQuery.of(0, 20));

            assertThat(page.getContent()).containsExactly(feedId);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("본인이면 비공개 피드까지 조회한다")
        void includesPrivateForOwner() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findIdPageByUserId(
                            author, List.of(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE), pageable))
                    .willReturn(new SliceImpl<>(List.of(feedId), pageable, false));

            Slice<UUID> page = feedService.getUserFeedIdPage(author, author, PageQuery.of(0, 20));

            assertThat(page.getContent()).containsExactly(feedId);
        }
    }

    @Nested
    @DisplayName("볼 수 있는 피드를 조회할 때")
    class GetVisibleFeed {

        private Feed feedExists(FeedVisibility visibility) {
            Feed feed = FeedFixture.feedOf(workout, visibility, false);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findById(feed.getId())).willReturn(Optional.of(feed));

            return feed;
        }

        @Test
        @DisplayName("없는 피드면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenFeedMissing() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedService.getVisibleFeed(viewer, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenBlocked() {
            Feed feed = feedExists(FeedVisibility.PUBLIC);
            given(blockRepository.existsBetween(viewer, author)).willReturn(true);

            assertThatThrownBy(() -> feedService.getVisibleFeed(viewer, feed.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenPrivate() {
            Feed feed = feedExists(FeedVisibility.PRIVATE);

            assertThatThrownBy(() -> feedService.getVisibleFeed(viewer, feed.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }
    }

    @Nested
    @DisplayName("운동 기록에 연결된 볼 수 있는 피드를 조회할 때")
    class GetSharedWorkout {

        @Test
        @DisplayName("피드가 없는 기록을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsWithoutFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedService.getSharedWorkout(workout, viewer))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        @DisplayName("피드가 없는 자기 기록이면 null 을 돌려준다")
        void returnsNullWhenOwnerViewsWithoutFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            assertThat(feedService.getSharedWorkout(workout, author).feed()).isNull();
        }

        @Test
        @DisplayName("비공개 피드를 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsPrivate() {
            Feed feed = FeedFixture.feedOf(workout, FeedVisibility.PRIVATE, false);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            assertThatThrownBy(() -> feedService.getSharedWorkout(workout, viewer))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void notFoundWhenBlocked() {
            Feed feed = FeedFixture.feedOf(workout, FeedVisibility.PUBLIC, false);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));
            given(blockRepository.existsBetween(viewer, author)).willReturn(true);

            assertThatThrownBy(() -> feedService.getSharedWorkout(workout, viewer))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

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

            feedService.createFeed(workout, FeedFixture.BENCH_FEED_TITLE, new WorkoutShare("오운완", false, true, null));

            ArgumentCaptor<Feed> captor = ArgumentCaptor.forClass(Feed.class);
            verify(feedRepository).save(captor.capture());
            Feed feed = captor.getValue();
            assertThat(feed.getWorkoutId()).isEqualTo(workout.getId());
            assertThat(feed.getTitle()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
            assertThat(feed.getSharing().isHideHeartRate()).isTrue();
        }

        @Test
        @DisplayName("같은 트랜잭션에 fan-out 아웃박스를 남기고 피드 생성 이벤트를 발행한다")
        void savesOutboxAndPublishesFeedCreated() {
            feedSaved();

            feedService.createFeed(workout, FeedFixture.BENCH_FEED_TITLE, new WorkoutShare(null, true, null, null));

            verify(feedFanOutOutboxRepository)
                    .save(argThat(outbox -> outbox.getFeedId().equals(feedId)));
            verify(eventPublisher).publishEvent(new FeedCreatedEvent(feedId));
        }
    }

    @Nested
    @DisplayName("기록이 수정됐을 때")
    class UpdateTitleByWorkoutId {

        @Test
        @DisplayName("피드가 있으면 제목을 바꾸고 그 피드 카드 캐시를 무효화하는 이벤트를 발행한다")
        void retitlesAndPublishesFeedChangedWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.updateTitleByWorkoutId(workout.getId(), "토요일 아침 등 운동");

            assertThat(feed.getTitle()).isEqualTo("토요일 아침 등 운동");
            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 이벤트를 발행하지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedService.updateTitleByWorkoutId(workout.getId(), "토요일 아침 등 운동");

            verify(eventPublisher, never()).publishEvent(any());
        }
    }

    @Nested
    @DisplayName("피드를 삭제할 때")
    class DeleteByWorkoutId {

        @Test
        @DisplayName("기록이 삭제돼 피드가 있으면 삭제 예고 이벤트를 먼저 발행하고 딸린 댓글·좋아요를 지운 뒤 피드를 지우고 캐시 무효화 이벤트를 발행한다")
        void removesDependentsBeforeFeed() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.of(feed));

            feedService.deleteByWorkoutId(workout.getId());

            InOrder order = inOrder(
                    eventPublisher,
                    feedCommentLikeRepository,
                    feedCommentRepository,
                    feedLikeRepository,
                    feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 아무것도 지우지 않는다")
        void skipsWhenNoFeed() {
            given(feedRepository.findByWorkoutId(workout.getId())).willReturn(Optional.empty());

            feedService.deleteByWorkoutId(workout.getId());

            verify(feedRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("신고가 해결돼 피드를 지울 때")
    class DeleteReportedFeed {

        private final UUID feedId = UUID.randomUUID();

        @Test
        @DisplayName("피드가 있으면 딸린 댓글·좋아요와 함께 지운다")
        void removesFeedWithDependents() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));

            feedService.deleteReportedFeed(feedId);

            InOrder order = inOrder(eventPublisher, feedCommentRepository, feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 이미 없으면 아무것도 지우지 않는다")
        void skipsWhenFeedAlreadyGone() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            feedService.deleteReportedFeed(feedId);

            verify(feedRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        private final UUID userId = UUID.randomUUID();

        @Test
        @DisplayName("댓글 좋아요·댓글·좋아요를 지운 뒤 피드를 지운다")
        void deletesReactionsBeforeFeeds() {
            feedService.deleteAllOf(userId);

            InOrder order =
                    inOrder(feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            order.verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            order.verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            order.verify(feedRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("지운 피드의 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChanged() {
            List<UUID> feedIds = List.of(UUID.randomUUID());
            given(feedRepository.findIdsByUserId(userId)).willReturn(feedIds);

            feedService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(new FeedChangedEvent(feedIds));
        }

        @Test
        @DisplayName("남의 피드에 남긴 좋아요·댓글만큼 그 피드의 반응 수를 줄이는 이벤트를 발행한다")
        void publishesReactionDecrements() {
            UUID likedFeed = UUID.randomUUID();
            UUID commentedFeed = UUID.randomUUID();
            given(feedLikeRepository.findFeedIdsLikedBy(userId)).willReturn(List.of(likedFeed));
            given(feedCommentRepository.countAllByUserIdGroupByFeedId(userId))
                    .willReturn(List.of(new FeedCount(commentedFeed, 3)));

            feedService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(FeedReactionChangedEvent.unliked(likedFeed));
            verify(eventPublisher).publishEvent(FeedReactionChangedEvent.commentsRemoved(commentedFeed, 3));
        }
    }
}
