package com.fitset.api.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class GetUserFeedsUseCaseTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetUserFeedsUseCase getUserFeedsUseCase;

    private final UUID viewer = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    @BeforeEach
    void 좋아요_댓글_수는_기본으로_비어_있다() {
        lenient().when(feedLikeRepository.countAllByFeedIdIn(any())).thenReturn(new FeedCounts(List.of()));
        lenient().when(feedCommentRepository.countAllByFeedIdIn(any())).thenReturn(new FeedCounts(List.of()));
    }

    private void 작성자의_피드가_있다(UUID loginUserId, List<FeedVisibility> visibilities, boolean hasNext, Feed... feeds) {
        given(userReachabilityService.getReachableProfile(loginUserId, author)).willReturn(UserProfileFixture.profile(author));
        given(feedRepository.findPageByUserId(author, visibilities, pageable))
                .willReturn(new SliceImpl<>(List.of(feeds), pageable, hasNext));
    }

    @Nested
    class 사용자는_특정_사용자의_피드_목록을_볼_수_있다 {

        @Test
        void 피드가_없으면_빈_목록이다() {
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), false);

            GetUserFeedsUseCase.Output output =
                    getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(viewer, author, 0, 20));

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 남의_피드는_공개_피드만_조회하고_작성자_프로필을_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), true, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            GetUserFeedsUseCase.Output output =
                    getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(viewer, author, 0, 20));

            // then
            assertThat(output.hasNext()).isTrue();
            assertThat(output.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(feed.getId());
                assertThat(item.author().userId()).isEqualTo(author);
                assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            });
        }

        @Test
        void 본인이면_비공개_피드까지_조회한다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            작성자의_피드가_있다(author, List.of(FeedVisibility.PUBLIC, FeedVisibility.PRIVATE), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));

            // when
            GetUserFeedsUseCase.Output output =
                    getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(author, author, 0, 20));

            // then
            assertThat(output.items()).extracting(GetUserFeedsUseCase.Output.Feed::id).containsExactly(feed.getId());
        }

        @Test
        void 피드마다_좋아요_댓글_수와_내가_좋아요했는지를_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            List<UUID> feedIds = List.of(feed.getId());
            작성자의_피드가_있다(viewer, List.of(FeedVisibility.PUBLIC), false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 5))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 1))));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(feedIds);

            // when
            GetUserFeedsUseCase.Output.Feed item =
                    getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(viewer, author, 0, 20)).items().getFirst();

            // then
            assertThat(item.likeCount()).isEqualTo(5);
            assertThat(item.commentCount()).isEqualTo(1);
            assertThat(item.likedByMe()).isTrue();
        }
    }
}
