package com.fitset.admin.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class AdminContentServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock FeedDeletionService feedDeletionService;
    @InjectMocks AdminContentService adminContentService;

    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    @Nested
    class 관리자는_최신_피드를_볼_수_있다 {

        @Test
        void 피드가_없으면_빈_목록이다() {
            given(feedRepository.findLatestPage(pageable)).willReturn(new SliceImpl<>(List.of(), pageable, false));

            FeedListResponse response = adminContentService.getFeeds(0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 피드마다_작성자_닉네임과_좋아요_댓글_수를_붙이고_다음_페이지_여부를_전달한다() {
            // given
            UUID author = UUID.randomUUID();
            Workout popularWorkout = FeedFixture.benchWorkout(author);
            Workout quietWorkout = FeedFixture.benchWorkout(author);
            Feed popularFeed = FeedFixture.benchFeed(popularWorkout);
            Feed quietFeed = FeedFixture.benchFeed(quietWorkout);
            List<UUID> feedIds = List.of(popularFeed.getId(), quietFeed.getId());
            given(feedRepository.findLatestPage(pageable))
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
            FeedListResponse response = adminContentService.getFeeds(0, 20);

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items()).extracting(FeedListResponse.FeedResponse::id)
                    .containsExactly(popularFeed.getId(), quietFeed.getId());
            assertThat(response.items()).allSatisfy(item -> {
                assertThat(item.userId()).isEqualTo(author);
                assertThat(item.nickname()).isEqualTo(UserProfileFixture.NICKNAME);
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
    class 관리자는_누구의_피드든_삭제할_수_있다 {

        private final UUID feedId = UUID.randomUUID();

        @Test
        void 피드가_없으면_FEED_NOT_FOUND_예외이고_삭제하지_않는다() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminContentService.deleteFeed(feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedDeletionService, never()).deleteFeed(any());
        }

        @Test
        void 피드가_있으면_삭제한다() {
            Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));

            adminContentService.deleteFeed(feedId);

            verify(feedDeletionService).deleteFeed(feed);
        }
    }

    @Nested
    class 관리자는_최신_댓글을_볼_수_있다 {

        @Test
        void 댓글이_없으면_빈_목록이다() {
            given(feedCommentRepository.findLatestPage(pageable)).willReturn(new SliceImpl<>(List.of(), pageable, false));

            CommentListResponse response = adminContentService.getComments(0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 댓글마다_작성자_닉네임을_붙이고_다음_페이지_여부를_전달한다() {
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
            CommentListResponse response = adminContentService.getComments(0, 20);

            // then
            assertThat(response.hasNext()).isTrue();
            assertThat(response.items())
                    .extracting(CommentListResponse.CommentResponse::userId,
                            CommentListResponse.CommentResponse::nickname,
                            CommentListResponse.CommentResponse::content)
                    .containsExactly(
                            tuple(writer, UserProfileFixture.NICKNAME, FeedFixture.COMMENT_CONTENT),
                            tuple(withdrawn, null, FeedFixture.COMMENT_CONTENT));
        }
    }

    @Nested
    class 관리자는_누구의_댓글이든_삭제할_수_있다 {

        private final UUID commentId = UUID.randomUUID();

        @Test
        void 댓글이_없으면_COMMENT_NOT_FOUND_예외이고_삭제하지_않는다() {
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminContentService.deleteComment(commentId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
            verify(feedDeletionService, never()).deleteComment(any());
        }

        @Test
        void 댓글이_있으면_삭제한다() {
            FeedComment comment = new FeedComment(UUID.randomUUID(), UUID.randomUUID(), FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(commentId)).willReturn(Optional.of(comment));

            adminContentService.deleteComment(commentId);

            verify(feedDeletionService).deleteComment(comment);
        }
    }
}
