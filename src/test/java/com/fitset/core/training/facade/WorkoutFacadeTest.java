package com.fitset.core.training.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedSharing;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.social.service.FeedReactionCountService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 파사드")
class WorkoutFacadeTest {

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
    WorkoutFacade workoutFacade;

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
            lenient()
                    .when(exerciseService.getExerciseMusclesByExerciseIds(any()))
                    .thenReturn(new ExerciseMuscles(List.of()));
        }

        private Feed feedExists(UUID viewer, FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedService.getVisibleFeedForWorkout(workout, viewer)).willReturn(feed);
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
            given(feedService.getVisibleFeedForWorkout(workout, owner)).willReturn(null);

            WorkoutDetailResponse response = workoutFacade.getWorkout(owner, workoutId);

            assertThat(response.id()).isEqualTo(workoutId);
            assertThat(response.feed()).isNull();
            assertThat(response.calories()).isNull();
            assertThat(response.exercises()).singleElement().satisfies(exercise -> {
                assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                assertThat(exercise.sets())
                        .extracting(WorkoutDetailResponse.SetResponse::weight)
                        .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            });
        }

        @Test
        @DisplayName("체중 기록과 최고 기록 세트와 심박을 함께 계산해 붙인다")
        void attachesCaloriesPersonalRecordAndHeartRate() {
            workoutExists();
            given(feedService.getVisibleFeedForWorkout(workout, owner)).willReturn(null);
            given(bodyWeightService.findWeightAt(owner, WorkoutFixture.STARTED_AT))
                    .willReturn(new BigDecimal("70"));
            WorkoutExerciseSet firstSet =
                    workout.getExercises().getFirst().getSets().getFirst();
            given(workoutService.getPersonalRecordIds(owner, Set.of(exerciseId)))
                    .willReturn(List.of(firstSet.getId()));
            given(workoutService.findHeartRate(workoutId)).willReturn(WorkoutFixture.heartRate(workout));

            WorkoutDetailResponse response = workoutFacade.getWorkout(owner, workoutId);

            assertThat(response.calories()).isEqualTo(245);
            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                    .containsExactly(true, false);
            assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 무게·1RM 을 가리고 심박은 조회하지 않는다")
        void hidesWeightAndHeartRateForStranger() {
            workoutExists();
            feedExists(stranger, FeedVisibility.PUBLIC, true, true);

            WorkoutDetailResponse response = workoutFacade.getWorkout(stranger, workoutId);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
            verify(workoutService, never()).findHeartRate(any());
        }

        @Test
        @DisplayName("심박을 숨기지 않아도 남에게는 최대 심박을 가린다")
        void hidesMaxHeartRateFromStranger() {
            workoutExists();
            feedExists(stranger, FeedVisibility.PUBLIC, false, false);
            given(workoutService.findHeartRate(workoutId)).willReturn(WorkoutFixture.heartRate(workout));

            WorkoutDetailResponse response = workoutFacade.getWorkout(stranger, workoutId);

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
            Feed feed = new Feed(workout, null, new FeedSharing(FeedVisibility.PUBLIC, false, false));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(workoutService.getWorkoutById(workoutId)).willReturn(workout);
            given(feedService.getVisibleFeedForWorkout(workout, stranger)).willReturn(feed);
            given(exerciseService.getExercisesByIds(Set.of(exerciseId))).willReturn(List.of(bench));

            WorkoutDetailV2Response response = workoutFacade.getWorkoutV2(stranger, workoutId);

            assertThat(response.feedId()).isEqualTo(feed.getId());
            verifyNoInteractions(commentService, feedLikeService, feedReactionCountService, profileService);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 가리고 심박은 조회하지 않는다")
        void hidesWeightAndHeartRateForStranger() {
            Feed feed = new Feed(workout, null, new FeedSharing(FeedVisibility.PUBLIC, true, true));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(workoutService.getWorkoutById(workoutId)).willReturn(workout);
            given(feedService.getVisibleFeedForWorkout(workout, stranger)).willReturn(feed);
            given(exerciseService.getExercisesByIds(Set.of(exerciseId))).willReturn(List.of(bench));

            WorkoutDetailV2Response response = workoutFacade.getWorkoutV2(stranger, workoutId);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
            verify(workoutService, never()).findHeartRate(any());
        }
    }

    @Nested
    @DisplayName("운동 기록을 저장할 때")
    class CreateWorkout {

        private final CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId);

        @Test
        @DisplayName("처음 요청이면 프로필·루틴·종목을 확인한 뒤 저장한다")
        void verifiesDependenciesAndCreatesOnFirstRequest() {
            List<Exercise> exercises = List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID()));
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            given(exerciseService.getRequiredExercisesByIds(Set.of(exerciseId))).willReturn(exercises);
            given(workoutService.createWorkout(owner, request, exercises))
                    .willReturn(new CreateWorkoutResponse(workoutId));

            CreateWorkoutResponse response = workoutFacade.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(profileService).verifyMyProfileExists(owner);
            verify(workoutService).verifyLinkedRoutineExists(routineId);
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void exerciseNotFoundAndNotSaved() {
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseService)
                    .getRequiredExercisesByIds(Set.of(exerciseId));

            assertThatThrownBy(() -> workoutFacade.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            CreateWorkoutResponse response = workoutFacade.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(profileService, never()).verifyMyProfileExists(any());
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }

        @Test
        @DisplayName("같은 clientId 의 기록이 삭제됐으면 WORKOUT_DELETED 예외가 발생한다")
        void workoutDeletedWhenSameClientIdDeleted() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            saved.delete();
            given(workoutService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            assertThatThrownBy(() -> workoutFacade.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
            verify(workoutService, never()).createWorkout(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("운동 기록을 수정할 때")
    class UpdateWorkout {

        private final UUID newExerciseId = UUID.randomUUID();
        private final UUID newRoutineId = UUID.randomUUID();
        private final UpdateWorkoutRequest request = new UpdateWorkoutRequest(
                newRoutineId,
                Instant.parse("2026-07-04T09:00:00Z"),
                Instant.parse("2026-07-04T09:30:00Z"),
                1200,
                List.of(new UpdateWorkoutRequest.ExerciseRequest(
                        newExerciseId,
                        List.of(new UpdateWorkoutRequest.SetRequest(new BigDecimal("100.00"), 5, null, 60)))));

        @Test
        @DisplayName("소유권·루틴·종목을 확인한 뒤 기록을 수정한다")
        void verifiesDependenciesBeforeUpdate() {
            List<Exercise> exercises = List.of(ExerciseFixture.benchPressEntity(newExerciseId, UUID.randomUUID()));
            given(exerciseService.getRequiredExercisesByIds(Set.of(newExerciseId)))
                    .willReturn(exercises);

            workoutFacade.updateWorkout(owner, workoutId, request);

            verify(workoutService).getOwnedWorkout(owner, workoutId);
            verify(workoutService).verifyLinkedRoutineExists(newRoutineId);
            verify(workoutService).updateWorkout(owner, workoutId, request, exercises);
        }
    }
}
