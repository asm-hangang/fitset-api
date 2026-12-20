package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.CommentLikeCount;
import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedSharing;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.legacy.service.LegacyWorkoutFeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import com.fitset.core.training.legacy.dto.WorkoutDetailResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 서비스")
class WorkoutDetailServiceTest {

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    @Mock
    BodyWeightService bodyWeightService;

    @Mock
    FeedService feedService;

    @Mock
    FeedLikeService feedLikeService;

    @Mock
    FeedReactionCountService feedReactionCountService;

    @Mock
    CommentService commentService;

    @InjectMocks
    WorkoutDetailService workoutDetailService;

    LegacyWorkoutFeedService legacyWorkoutFeedService;

    @BeforeEach
    void setUp() {
        legacyWorkoutFeedService = new LegacyWorkoutFeedService(
                workoutDetailService,
                exerciseService,
                profileService,
                feedLikeService,
                feedReactionCountService,
                commentService);
    }

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    @Nested
    @DisplayName("운동 기록 상세를 조회할 때")
    class GetWorkout {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        private void workoutExists() {
            given(workoutService.getWorkoutById(workoutId)).willReturn(workout);
            lenient()
                    .when(exerciseService.getExercisesByIds(Set.of(exerciseId)))
                    .thenReturn(List.of(bench));
        }

        private Feed feedExists(UUID viewer, FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(
                    workout,
                    FeedFixture.BENCH_FEED_TITLE,
                    null,
                    new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(exerciseService.getExercisesWithMusclesByIds(Set.of(exerciseId)))
                    .willReturn(List.of(bench));
            given(feedService.getSharedWorkout(workout, viewer)).willReturn(new SharedWorkout(workout, feed));
            lenient()
                    .when(feedReactionCountService.readAll(List.of(feed.getId())))
                    .thenReturn(FeedReactionCounts.of(List.of(), List.of()));
            lenient()
                    .when(profileService.getProfilesByUserIds(Set.of(owner)))
                    .thenReturn(List.of(UserProfileFixture.profile(owner)));

            return feed;
        }

        @Test
        @DisplayName("피드가 없는 자기 기록이면 종목 이름이 붙은 기록을 숨김 없이 피드 없이 돌려준다")
        void returnsNothingHiddenWithoutFeedToOwner() {
            workoutExists();
            given(feedService.getSharedWorkout(workout, owner)).willReturn(new SharedWorkout(workout, null));

            WorkoutDetailResponse response = legacyWorkoutFeedService.getWorkout(owner, workoutId);

            assertThat(response.id()).isEqualTo(workoutId);
            assertThat(response.feed()).isNull();
            verify(exerciseService, never()).getExercisesWithMusclesByIds(any());
            assertThat(response.calories()).isNull();
            assertThat(response.exercises()).singleElement().satisfies(exercise -> {
                assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                assertThat(exercise.sets())
                        .extracting(WorkoutDetailV2Response.SetResponse::weight)
                        .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            });
        }

        @Test
        @DisplayName("종목에 포함된 근육을 사용하고 표시할 댓글이 없으면 댓글 반응을 조회하지 않는다")
        void reusesMusclesAndSkipsReactionsForEmptyComments() {
            workoutExists();
            feedExists(owner, FeedVisibility.PUBLIC, false, false);
            UUID chest = UUID.randomUUID();
            UUID triceps = UUID.randomUUID();
            bench.replaceMuscles(List.of(chest), List.of(triceps));
            given(exerciseService.getMusclesByExerciseIds(Set.of(exerciseId)))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chest), MuscleCategoryFixture.tricepsEntity(triceps)));

            WorkoutDetailResponse.FeedResponse feed =
                    legacyWorkoutFeedService.getWorkout(owner, workoutId).feed();

            assertThat(feed.primaryMuscles())
                    .extracting(WorkoutDetailResponse.MuscleResponse::muscleId)
                    .containsExactly(chest);
            assertThat(feed.secondaryMuscles())
                    .extracting(WorkoutDetailResponse.MuscleResponse::muscleId)
                    .containsExactly(triceps);
            assertThat(feed.comments()).isEmpty();
            verify(exerciseService, never()).getExercisesByIds(any());
            verify(exerciseService, never()).getExerciseMusclesByExerciseIds(any());
            verify(commentService, never()).getCommentLikeCounts(any());
            verify(commentService, never()).getLikedCommentIds(any(), any());
        }

        @Test
        @DisplayName("표시할 댓글이 있으면 댓글의 좋아요 수와 내 좋아요 여부를 유지한다")
        void includesCommentReactions() {
            workoutExists();
            Feed feed = feedExists(owner, FeedVisibility.PUBLIC, false, false);
            FeedComment comment = new FeedComment(feed.getId(), owner, "오늘 운동 완료");
            UUID commentId = UUID.randomUUID();
            ReflectionTestUtils.setField(comment, "id", commentId);
            given(commentService.getVisibleComments(feed.getId(), owner)).willReturn(List.of(comment));
            given(commentService.getCommentLikeCounts(feed.getId()))
                    .willReturn(new CommentLikeCounts(List.of(new CommentLikeCount(commentId, 3))));
            given(commentService.getLikedCommentIds(feed.getId(), owner)).willReturn(List.of(commentId));

            WorkoutDetailResponse response = legacyWorkoutFeedService.getWorkout(owner, workoutId);

            assertThat(response.feed().comments()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(commentId);
                assertThat(item.likeCount()).isEqualTo(3);
                assertThat(item.likedByMe()).isTrue();
            });
        }

        @Test
        @DisplayName("체중 기록과 최고 기록 세트와 심박을 함께 계산해 붙인다")
        void attachesCaloriesPersonalRecordAndHeartRate() {
            workoutExists();
            given(feedService.getSharedWorkout(workout, owner)).willReturn(new SharedWorkout(workout, null));
            given(bodyWeightService.findWeightAt(owner, WorkoutFixture.STARTED_AT))
                    .willReturn(new BigDecimal("70"));
            WorkoutExerciseSet firstSet =
                    workout.getExercises().getFirst().getSets().getFirst();
            given(workoutService.getPersonalRecordIds(owner, Set.of(exerciseId)))
                    .willReturn(List.of(firstSet.getId()));
            WorkoutFixture.heartRate(workout);

            WorkoutDetailResponse response = legacyWorkoutFeedService.getWorkout(owner, workoutId);

            assertThat(response.calories()).isEqualTo(245);
            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailV2Response.SetResponse::personalRecord)
                    .containsExactly(true, false);
            assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 무게·1RM 을 가리고 심박을 돌려주지 않는다")
        void hidesWeightAndHeartRateForStranger() {
            workoutExists();
            feedExists(stranger, FeedVisibility.PUBLIC, true, true);

            WorkoutDetailResponse response = legacyWorkoutFeedService.getWorkout(stranger, workoutId);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
        }

        @Test
        @DisplayName("심박을 숨기지 않아도 남에게는 최대 심박을 가린다")
        void hidesMaxHeartRateFromStranger() {
            workoutExists();
            feedExists(stranger, FeedVisibility.PUBLIC, false, false);
            WorkoutFixture.heartRate(workout);

            WorkoutDetailResponse response = legacyWorkoutFeedService.getWorkout(stranger, workoutId);

            assertThat(response.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
            assertThat(response.heartRate().maxBpm()).isNull();
        }
    }

    @Nested
    @DisplayName("v2 운동 기록 상세를 조회할 때")
    class GetWorkoutV2 {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        @Test
        @DisplayName("공개 피드면 피드 식별자만 돌려주고 댓글·좋아요·프로필은 조회하지 않는다")
        void returnsFeedIdOnlyWithoutReadingFeedContent() {
            Feed feed = new Feed(
                    workout, FeedFixture.BENCH_FEED_TITLE, null, new FeedSharing(FeedVisibility.PUBLIC, false, false));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(workoutService.getWorkoutById(workoutId)).willReturn(workout);
            given(feedService.getSharedWorkout(workout, stranger)).willReturn(new SharedWorkout(workout, feed));
            given(exerciseService.getExercisesByIds(Set.of(exerciseId))).willReturn(List.of(bench));

            WorkoutDetailV2Response response = workoutDetailService.getWorkoutV2(stranger, workoutId);

            assertThat(response.feedId()).isEqualTo(feed.getId());
            verify(exerciseService, never()).getExercisesWithMusclesByIds(any());
            verifyNoInteractions(commentService, feedLikeService, feedReactionCountService, profileService);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 가리고 심박을 돌려주지 않는다")
        void hidesWeightAndHeartRateForStranger() {
            Feed feed = new Feed(
                    workout, FeedFixture.BENCH_FEED_TITLE, null, new FeedSharing(FeedVisibility.PUBLIC, true, true));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(workoutService.getWorkoutById(workoutId)).willReturn(workout);
            given(feedService.getSharedWorkout(workout, stranger)).willReturn(new SharedWorkout(workout, feed));
            given(exerciseService.getExercisesByIds(Set.of(exerciseId))).willReturn(List.of(bench));

            WorkoutDetailV2Response response = workoutDetailService.getWorkoutV2(stranger, workoutId);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
        }
    }
}
