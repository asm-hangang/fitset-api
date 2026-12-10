package com.fitset.admin.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.CommentLikeCount;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 콘텐츠 서비스")
class AdminContentServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    AdminContentService adminContentService;

    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    @BeforeEach
    void exerciseMusclesEmptyByDefault() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    @Nested
    @DisplayName("피드 목록을 조회할 때")
    class GetFeeds {

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            given(feedRepository.findLatestPage(null, pageable))
                    .willReturn(new SliceImpl<>(List.of(), pageable, false));

            FeedListResponse response = adminContentService.getFeeds(null, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("피드마다 작성자 닉네임과 좋아요·댓글 수를 붙이고 다음 페이지 여부를 전달한다")
        void attachesAuthorNicknameCountsAndHasNext() {
            // given
            UUID author = UUID.randomUUID();
            Workout popularWorkout = FeedFixture.benchWorkout(author);
            Workout quietWorkout = FeedFixture.benchWorkout(author);
            Feed popularFeed = FeedFixture.benchFeed(popularWorkout);
            Feed quietFeed = FeedFixture.benchFeed(quietWorkout);
            List<UUID> feedIds = List.of(popularFeed.getId(), quietFeed.getId());
            given(feedRepository.findLatestPage(null, pageable))
                    .willReturn(new SliceImpl<>(List.of(popularFeed, quietFeed), pageable, true));
            given(workoutRepository.findAllByIdIn(List.of(popularWorkout.getId(), quietWorkout.getId())))
                    .willReturn(List.of(popularWorkout, quietWorkout));
            given(userProfileRepository.findAllByUserIdIn(List.of(author, author)))
                    .willReturn(List.of(UserProfileFixture.profile(author)));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 7))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 4))));

            // when
            FeedListResponse response = adminContentService.getFeeds(null, PageQuery.of(0, 20));

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items())
                    .extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(popularFeed.getId(), quietFeed.getId());
            assertThat(response.items()).allSatisfy(item -> {
                assertThat(item.userId()).isEqualTo(author);
                assertThat(item.nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
                assertThat(item.visibility()).isEqualTo(FeedVisibility.PUBLIC);
                assertThat(item.title()).isEqualTo("금요일 저녁 운동");
            });
            assertThat(response.items().get(0).likeCount()).isEqualTo(7);
            assertThat(response.items().get(0).commentCount()).isEqualTo(4);
            assertThat(response.items().get(1).likeCount()).isZero();
            assertThat(response.items().get(1).commentCount()).isZero();
        }
    }

    @Nested
    @DisplayName("피드 상세를 조회할 때")
    class GetFeed {

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFound() {
            UUID feedId = UUID.randomUUID();
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminContentService.getFeed(feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("작성자와 댓글 작성자 프로필을 함께 읽어 닉네임과 댓글 좋아요 수를 붙인다")
        void attachesProfilesAndCommentLikeCounts() {
            // given
            UUID author = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            FeedComment comment = new FeedComment(feed.getId(), commenter, FeedFixture.COMMENT_CONTENT);
            UUID commentId = UUID.randomUUID();
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(feedRepository.findById(feed.getId())).willReturn(Optional.of(feed));
            given(workoutRepository.findByIdAndDeletedAtIsNull(workout.getId())).willReturn(Optional.of(workout));
            given(feedLikeRepository.countByFeedId(feed.getId())).willReturn(5L);
            given(feedCommentRepository.findAllByFeedIdOrderByCreatedAtAscIdAsc(feed.getId()))
                    .willReturn(List.of(comment));
            given(feedCommentLikeRepository.countAllByFeedId(feed.getId()))
                    .willReturn(new CommentLikeCounts(List.of(new CommentLikeCount(commentId, 2))));
            given(userProfileRepository.findAllByUserIdIn(List.of(author, commenter)))
                    .willReturn(
                            List.of(UserProfileFixture.profile(author), UserProfileFixture.profile(commenter, "댓글러")));

            // when
            FeedDetailResponse response = adminContentService.getFeed(feed.getId());

            // then
            assertThat(response.nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
            assertThat(response.likeCount()).isEqualTo(5);
            assertThat(response.commentCount()).isEqualTo(1);
            assertThat(response.workout().setCount()).isEqualTo(2);
            assertThat(response.comments())
                    .extracting(
                            FeedDetailResponse.CommentResponse::nickname, FeedDetailResponse.CommentResponse::likeCount)
                    .containsExactly(tuple("댓글러", 2L));
        }
    }

    @Nested
    @DisplayName("피드를 삭제할 때")
    class DeleteFeed {

        private final UUID feedId = UUID.randomUUID();

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생하고 삭제하지 않는다")
        void feedNotFoundAndNotDeleted() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminContentService.deleteFeed(feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedRepository, never()).delete(any());
        }

        @Test
        @DisplayName("피드가 있으면 삭제한다")
        void deletesWhenFeedExists() {
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(UUID.randomUUID()));
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));

            adminContentService.deleteFeed(feedId);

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
    }

    @Nested
    @DisplayName("댓글 목록을 조회할 때")
    class GetComments {

        @Test
        @DisplayName("댓글이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoComment() {
            given(feedCommentRepository.findLatestPage(pageable))
                    .willReturn(new SliceImpl<>(List.of(), pageable, false));

            CommentListResponse response = adminContentService.getComments(PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("댓글마다 작성자 닉네임을 붙이고 다음 페이지 여부를 전달한다")
        void attachesAuthorNicknameAndHasNext() {
            // given
            UUID writer = UUID.randomUUID();
            UUID withdrawn = UUID.randomUUID();
            FeedComment written = new FeedComment(UUID.randomUUID(), writer, FeedFixture.COMMENT_CONTENT);
            FeedComment orphaned = new FeedComment(UUID.randomUUID(), withdrawn, FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findLatestPage(pageable))
                    .willReturn(new SliceImpl<>(List.of(written, orphaned), pageable, true));
            given(userProfileRepository.findAllByUserIdIn(List.of(writer, withdrawn)))
                    .willReturn(List.of(UserProfileFixture.profile(writer)));

            // when
            CommentListResponse response = adminContentService.getComments(PageQuery.of(0, 20));

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items())
                    .extracting(
                            CommentListResponse.CommentResponse::userId,
                            CommentListResponse.CommentResponse::nickname,
                            CommentListResponse.CommentResponse::content)
                    .containsExactly(
                            tuple(writer, UserProfileFixture.nicknameOf(writer), FeedFixture.COMMENT_CONTENT),
                            tuple(withdrawn, null, FeedFixture.COMMENT_CONTENT));
        }
    }

    @Nested
    @DisplayName("댓글을 삭제할 때")
    class DeleteComment {

        private final UUID commentId = UUID.randomUUID();

        @Test
        @DisplayName("댓글이 없으면 COMMENT_NOT_FOUND 예외가 발생하고 삭제하지 않는다")
        void commentNotFoundAndNotDeleted() {
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminContentService.deleteComment(commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedCommentRepository, never()).delete(any());
        }

        @Test
        @DisplayName("댓글이 있으면 삭제한다")
        void deletesWhenCommentExists() {
            FeedComment comment = new FeedComment(UUID.randomUUID(), UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.of(comment));

            adminContentService.deleteComment(commentId);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(comment.getId());
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(comment.getId()));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher)
                    .publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
        }
    }
}
