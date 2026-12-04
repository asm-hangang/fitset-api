package com.fitset.admin.social.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.admin.social.service.AdminContentService;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCount;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 콘텐츠 파사드")
class AdminContentFacadeTest {

    @Mock
    AdminContentService adminContentService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    AdminContentFacade adminContentFacade;

    private final PageQuery pageQuery = PageQuery.of(0, 20);
    private final Pageable pageable = pageQuery.toPageRequest();

    @BeforeEach
    void exerciseMusclesEmptyByDefault() {
        lenient()
                .when(exerciseService.getExerciseMusclesByExerciseIds(any()))
                .thenReturn(new ExerciseMuscles(List.of()));
    }

    @Nested
    @DisplayName("피드 목록을 조회할 때")
    class GetFeeds {

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            given(adminContentService.getFeedPage(null, pageQuery))
                    .willReturn(new SliceImpl<>(List.of(), pageable, false));

            FeedListResponse response = adminContentFacade.getFeeds(null, pageQuery);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("피드마다 작성자 닉네임과 좋아요·댓글 수를 붙이고 다음 페이지 여부를 전달한다")
        void attachesAuthorNicknameCountsAndHasNext() {
            UUID author = UUID.randomUUID();
            Workout popularWorkout = FeedFixture.benchWorkout(author);
            Workout quietWorkout = FeedFixture.benchWorkout(author);
            Feed popularFeed = FeedFixture.benchFeed(popularWorkout);
            Feed quietFeed = FeedFixture.benchFeed(quietWorkout);
            List<UUID> feedIds = List.of(popularFeed.getId(), quietFeed.getId());

            given(adminContentService.getFeedPage(null, pageQuery))
                    .willReturn(new SliceImpl<>(List.of(popularFeed, quietFeed), pageable, true));
            given(workoutService.getWorkoutsByIds(List.of(popularWorkout.getId(), quietWorkout.getId())))
                    .willReturn(List.of(popularWorkout, quietWorkout));
            given(profileService.getProfilesByUserIds(List.of(author, author)))
                    .willReturn(List.of(UserProfileFixture.profile(author)));
            given(adminContentService.countLikesByFeedIds(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 7))));
            given(adminContentService.countCommentsByFeedIds(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(popularFeed.getId(), 4))));

            FeedListResponse response = adminContentFacade.getFeeds(null, pageQuery);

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
        @DisplayName("작성자와 댓글 작성자 프로필을 함께 읽어 닉네임과 댓글 좋아요 수를 붙인다")
        void attachesProfilesAndCommentLikeCounts() {
            UUID author = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            FeedComment comment = new FeedComment(feed.getId(), commenter, FeedFixture.COMMENT_CONTENT);
            UUID commentId = UUID.randomUUID();
            ReflectionTestUtils.setField(comment, "id", commentId);

            given(adminContentService.getFeed(feed.getId())).willReturn(feed);
            given(workoutService.getWorkoutById(workout.getId())).willReturn(workout);
            given(adminContentService.countLikes(feed.getId())).willReturn(5L);
            given(adminContentService.getCommentsByFeedId(feed.getId())).willReturn(List.of(comment));
            given(adminContentService.countCommentLikes(feed.getId()))
                    .willReturn(new CommentLikeCounts(List.of(new CommentLikeCount(commentId, 2))));
            given(profileService.getProfilesByUserIds(List.of(author, commenter)))
                    .willReturn(
                            List.of(UserProfileFixture.profile(author), UserProfileFixture.profile(commenter, "댓글러")));

            FeedDetailResponse response = adminContentFacade.getFeed(feed.getId());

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
    @DisplayName("댓글 목록을 조회할 때")
    class GetComments {

        @Test
        @DisplayName("댓글마다 작성자 닉네임을 붙이고 다음 페이지 여부를 전달한다")
        void attachesAuthorNicknameAndHasNext() {
            UUID writer = UUID.randomUUID();
            UUID withdrawn = UUID.randomUUID();
            FeedComment written = new FeedComment(UUID.randomUUID(), writer, FeedFixture.COMMENT_CONTENT);
            FeedComment orphaned = new FeedComment(UUID.randomUUID(), withdrawn, FeedFixture.COMMENT_CONTENT);
            given(adminContentService.getCommentPage(pageQuery))
                    .willReturn(new SliceImpl<>(List.of(written, orphaned), pageable, true));
            given(profileService.getProfilesByUserIds(List.of(writer, withdrawn)))
                    .willReturn(List.of(UserProfileFixture.profile(writer)));

            CommentListResponse response = adminContentFacade.getComments(pageQuery);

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
    @DisplayName("피드와 댓글을 삭제할 때")
    class DeleteContent {

        @Test
        @DisplayName("각각 피드 서비스와 댓글 서비스에 위임한다")
        void delegatesDeletionToCoreServices() {
            UUID feedId = UUID.randomUUID();
            UUID commentId = UUID.randomUUID();

            adminContentFacade.deleteFeed(feedId);
            adminContentFacade.deleteComment(commentId);

            verify(feedService).deleteFeedById(feedId);
            verify(commentService).deleteCommentById(commentId);
        }
    }
}
