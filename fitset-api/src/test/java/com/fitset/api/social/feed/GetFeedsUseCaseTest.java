package com.fitset.api.social.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedCounts;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Set;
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
class GetFeedsUseCaseTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FollowRepository followRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks GetFeedsUseCase getFeedsUseCase;

    private final UUID viewer = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();
    private final GetFeedsUseCase.Input input = new GetFeedsUseCase.Input(viewer, 0, 20);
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

    private void 타임라인에_피드가_있다(boolean hasNext, Feed... feeds) {
        List<UUID> feedIds = List.of(feeds).stream().map(Feed::getId).toList();
        given(followRepository.findFolloweeIdsByFollowerId(viewer)).willReturn(List.of(followee));
        given(feedRepository.findTimelineIdPage(
                viewer, List.of(viewer, followee), List.of(FeedVisibility.PUBLIC), pageable))
                .willReturn(new SliceImpl<>(feedIds, pageable, hasNext));
        given(feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(feedIds)).willReturn(List.of(feeds));
    }

    @Nested
    class 사용자는_나와_팔로우한_사람의_피드를_모아_볼_수_있다 {

        @Test
        void 피드가_없으면_빈_목록이다() {
            타임라인에_피드가_있다(false);

            GetFeedsUseCase.Output output = getFeedsUseCase.execute(input);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 다음_페이지_여부를_그대로_전달한다() {
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            타임라인에_피드가_있다(true, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            assertThat(getFeedsUseCase.execute(input).hasNext()).isTrue();
        }

        @Test
        void 피드마다_좋아요_댓글_수와_내가_좋아요했는지를_붙인다() {
            // given
            Workout likedWorkout = FeedFixture.benchWorkout(followee);
            Workout untouchedWorkout = FeedFixture.benchWorkout(viewer);
            Feed likedFeed = FeedFixture.benchFeed(likedWorkout);
            Feed untouchedFeed = FeedFixture.benchFeed(untouchedWorkout);
            List<UUID> feedIds = List.of(likedFeed.getId(), untouchedFeed.getId());
            타임라인에_피드가_있다(false, likedFeed, untouchedFeed);
            given(workoutRepository.findAllByIdIn(List.of(likedWorkout.getId(), untouchedWorkout.getId())))
                    .willReturn(List.of(likedWorkout, untouchedWorkout));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee, viewer)))
                    .willReturn(List.of(UserProfileFixture.profile(followee), UserProfileFixture.profile(viewer)));
            given(feedLikeRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(likedFeed.getId(), 3))));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds)).willReturn(new FeedCounts(List.of(new FeedCount(likedFeed.getId(), 2))));
            given(feedLikeRepository.findFeedIdsLikedBy(viewer, feedIds)).willReturn(List.of(likedFeed.getId()));

            // when
            List<GetFeedsUseCase.Output.Feed> items = getFeedsUseCase.execute(input).items();

            // then
            assertThat(items).extracting(GetFeedsUseCase.Output.Feed::id).containsExactly(likedFeed.getId(), untouchedFeed.getId());
            assertThat(items.get(0).likeCount()).isEqualTo(3);
            assertThat(items.get(0).commentCount()).isEqualTo(2);
            assertThat(items.get(0).likedByMe()).isTrue();
            assertThat(items.get(1).likeCount()).isZero();
            assertThat(items.get(1).commentCount()).isZero();
            assertThat(items.get(1).likedByMe()).isFalse();
        }

        @Test
        void 작성자_프로필과_기록_요약을_붙인다() {
            // given
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            타임라인에_피드가_있다(false, feed);
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(new ExerciseMuscles(List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));
            given(userProfileRepository.findAllByUserIdIn(Set.of(followee)))
                    .willReturn(List.of(UserProfileFixture.profile(followee)));

            // when
            GetFeedsUseCase.Output.Feed item = getFeedsUseCase.execute(input).items().getFirst();

            // then
            assertThat(item.author().userId()).isEqualTo(followee);
            assertThat(item.author().nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(item.exerciseCount()).isEqualTo(1);
            assertThat(item.setCount()).isEqualTo(2);
            assertThat(item.primaryMuscles()).singleElement().satisfies(muscle -> {
                assertThat(muscle.muscleId()).isEqualTo(chestId);
                assertThat(muscle.activation()).isEqualTo(100);
            });
        }
    }
}
