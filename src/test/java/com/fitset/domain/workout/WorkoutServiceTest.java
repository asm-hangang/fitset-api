package com.fitset.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.CreateWorkoutRequest;
import com.fitset.api.dto.CreateWorkoutResponse;
import com.fitset.api.dto.UpdateWorkoutRequest;
import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.api.dto.WorkoutListResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.routine.RoutineRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedChangedEvent;
import com.fitset.domain.social.feed.FeedCreatedEvent;
import com.fitset.domain.social.feed.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.FeedLikeRepository;
import com.fitset.domain.social.feed.FeedReactionCountService;
import com.fitset.domain.social.feed.FeedReactionCounts;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.feed.FeedSharing;
import com.fitset.domain.social.feed.FeedVisibility;
import com.fitset.domain.social.member.UserReachabilityService;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.routine.RoutineFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 서비스")
class WorkoutServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock WorkoutQueryDslRepository workoutQueryDslRepository;
    @Mock WorkoutExerciseSetRepository workoutExerciseSetRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock RoutineRepository routineRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock BlockRepository blockRepository;
    @Mock UserReachabilityService userReachabilityService;
    @Mock FeedReactionCountService feedReactionCountService;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks WorkoutService workoutService;

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private void exercisesExist(UUID exerciseId) {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    private Workout workoutExists(Workout workout) {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));

        return workout;
    }

    private void noWorkout() {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());
    }

    @Nested
    @DisplayName("운동 기록 목록을 조회할 때")
    class GetWorkouts {

        private WorkoutListResponse getWorkouts(int page, int limit) {
            return workoutService.getWorkouts(owner, null, null, null, page, limit);
        }

        private void foundWorkouts(List<Workout> workouts, boolean hasNext) {
            given(workoutQueryDslRepository.findPage(eq(owner), any(), any(), any(), any()))
                    .willReturn(new SliceImpl<>(workouts, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("기록이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoWorkout() {
            foundWorkouts(List.of(), false);

            WorkoutListResponse response = getWorkouts(0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("루틴 이름이 붙고 루틴 없는 기록은 비어 있다")
        void attachesRoutineNameOrEmpty() {
            Workout fromRoutine = WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(routineId, exerciseId));
            Workout freeWorkout = WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(null, exerciseId));
            foundWorkouts(List.of(fromRoutine, freeWorkout), true);
            given(routineRepository.findAllByIdIn(List.of(routineId)))
                    .willReturn(List.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            WorkoutListResponse response = getWorkouts(0, 20);

            assertThat(response.items()).extracting(WorkoutListResponse.WorkoutResponse::routineName)
                    .containsExactly(RoutineFixture.CHEST_TEMPLATE_NAME, null);
            assertThat(response.items()).extracting(WorkoutListResponse.WorkoutResponse::exerciseCount)
                    .containsExactly(1, 1);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("페이지 크기가 범위를 벗어나면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenLimitOutOfRange() {
            assertThatThrownBy(() -> getWorkouts(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("운동 기록 상세를 조회할 때")
    class GetWorkout {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        @BeforeEach
        void emptyByDefault() {
            lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
            lenient().when(feedReactionCountService.getReactionCounts(any())).thenReturn(new FeedReactionCounts(Map.of()));
        }

        private WorkoutDetailResponse getWorkout(UUID viewer) {
            return workoutService.getWorkout(viewer, workoutId);
        }

        private void exercisesExist() {
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of(bench));
        }

        private void noFeed() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
        }

        private Feed feedExists(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            return feed;
        }

        private void feedAuthorProfileExists() {
            given(userProfileRepository.findAllByUserIdIn(Set.of(owner)))
                    .willReturn(List.of(UserProfileFixture.profile(owner)));
        }

        @Nested
        @DisplayName("자기 기록이면")
        class WhenOwn {

            @Test
            @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
            void notFoundWhenMissing() {
                noWorkout();

                assertThatThrownBy(() -> getWorkout(owner))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
            }

            @Test
            @DisplayName("피드가 없는 기록을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
            void forbiddenWhenStrangerViewsWithoutFeed() {
                workoutExists(workout);
                noFeed();

                assertThatThrownBy(() -> getWorkout(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            }

            @Test
            @DisplayName("피드가 없으면 소유자에게 종목 이름이 붙은 기록을 피드 없이 돌려준다")
            void returnsWithExerciseNamesWithoutFeedToOwner() {
                workoutExists(workout);
                noFeed();
                exercisesExist();

                WorkoutDetailResponse response = getWorkout(owner);

                assertThat(response.id()).isEqualTo(workoutId);
                assertThat(response.feed()).isNull();
                assertThat(response.calories()).isNull();
                assertThat(response.exercises()).singleElement()
                        .satisfies(exercise -> {
                            assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                            assertThat(exercise.sets()).extracting(WorkoutDetailResponse.SetResponse::weight)
                                    .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
                        });
            }

            @Test
            @DisplayName("체중 기록이 있으면 칼로리를 계산한다")
            void calculatesCaloriesWhenBodyWeightExists() {
                workoutExists(workout);
                noFeed();
                exercisesExist();
                given(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                        owner, WorkoutFixture.STARTED_AT))
                        .willReturn(Optional.of(new BodyWeightHistory(owner, new BigDecimal("70"), WorkoutFixture.STARTED_AT)));

                // 3.5 MET x 70kg x 1시간 = 245kcal
                assertThat(getWorkout(owner).calories()).isEqualTo(245);
            }

            @Test
            @DisplayName("종목별 최고 기록인 세트에 personalRecord 가 표시된다")
            void marksPersonalRecordSet() {
                workoutExists(workout);
                noFeed();
                exercisesExist();
                WorkoutExerciseSet firstSet = workout.getExercises().getFirst().getSets().getFirst();
                given(workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                owner, bench.getId()))
                        .willReturn(Optional.of(firstSet));

                WorkoutDetailResponse response = getWorkout(owner);

                assertThat(response.exercises().getFirst().sets())
                        .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                        .containsExactly(true, false);
            }

            @Test
            @DisplayName("소유자는 숨김 피드여도 최대 심박까지 본다")
            void ownerSeesMaxHeartRateEvenIfHidden() {
                workoutExists(workout);
                exercisesExist();
                feedExists(FeedVisibility.PUBLIC, true, true);
                feedAuthorProfileExists();
                given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                        .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

                WorkoutDetailResponse response = getWorkout(owner);

                assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
                assertThat(response.exercises().getFirst().sets()).extracting(WorkoutDetailResponse.SetResponse::weight)
                        .doesNotContainNull();
            }
        }

        @Nested
        @DisplayName("피드가 있는 남의 기록이면")
        class WhenOthersWithFeed {

            @Test
            @DisplayName("공개 피드면 남도 볼 수 있고 피드가 함께 온다")
            void strangerSeesWithFeedWhenPublic() {
                workoutExists(workout);
                exercisesExist();
                Feed feed = FeedFixture.benchFeed(workout);
                given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));
                feedAuthorProfileExists();

                WorkoutDetailResponse response = getWorkout(stranger);

                assertThat(response.feed().id()).isEqualTo(feed.getId());
                assertThat(response.feed().author().userId()).isEqualTo(owner);
                assertThat(response.feed().likedByMe()).isFalse();
                assertThat(response.feed().comments()).isEmpty();
            }

            @Test
            @DisplayName("비공개 피드를 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
            void feedForbiddenWhenStrangerViewsPrivate() {
                workoutExists(workout);
                feedExists(FeedVisibility.PRIVATE, false, false);

                assertThatThrownBy(() -> getWorkout(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            }

            @Test
            @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
            void feedNotFoundWhenBlocked() {
                workoutExists(workout);
                feedExists(FeedVisibility.PUBLIC, false, false);
                given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

                assertThatThrownBy(() -> getWorkout(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            }

            @Test
            @DisplayName("무게를 숨긴 피드는 남에게 무게와 1RM 을 가린다")
            void hidesWeightAndOneRepMaxFromStranger() {
                workoutExists(workout);
                exercisesExist();
                feedExists(FeedVisibility.PUBLIC, true, false);
                feedAuthorProfileExists();

                WorkoutDetailResponse response = getWorkout(stranger);

                assertThat(response.exercises().getFirst().sets())
                        .allSatisfy(set -> {
                            assertThat(set.weight()).isNull();
                            assertThat(set.oneRepMax()).isNull();
                        });
            }

            @Test
            @DisplayName("심박을 숨긴 피드는 남에게 심박을 주지 않고 조회하지도 않는다")
            void omitsHeartRateWithoutQueryingFromStranger() {
                workoutExists(workout);
                exercisesExist();
                feedExists(FeedVisibility.PUBLIC, false, true);
                feedAuthorProfileExists();

                WorkoutDetailResponse response = getWorkout(stranger);

                assertThat(response.heartRate()).isNull();
                verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
            }

            @Test
            @DisplayName("심박을 공개한 피드라도 남에게는 최대 심박을 가린다")
            void hidesMaxHeartRateFromStrangerEvenIfShown() {
                workoutExists(workout);
                exercisesExist();
                feedExists(FeedVisibility.PUBLIC, false, false);
                feedAuthorProfileExists();
                given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                        .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

                WorkoutDetailResponse response = getWorkout(stranger);

                assertThat(response.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
                assertThat(response.heartRate().maxBpm()).isNull();
            }
        }
    }

    @Nested
    @DisplayName("운동 기록을 저장할 때")
    class CreateWorkout {

        private final CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId);
        private final UUID feedId = UUID.randomUUID();

        private void firstRequest(CreateWorkoutRequest request) {
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            exercisesExist(exerciseId);
            given(workoutRepository.save(any())).willAnswer(invocation -> {
                Workout workout = invocation.getArgument(0);
                ReflectionTestUtils.setField(workout, "id", workoutId);
                return workout;
            });
            given(feedRepository.save(any())).willAnswer(invocation -> {
                Feed feed = invocation.getArgument(0);
                ReflectionTestUtils.setField(feed, "id", feedId);
                return feed;
            });
        }

        private Workout savedWorkoutWithSameClientId() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.of(saved));

            return saved;
        }

        @Test
        @DisplayName("처음 요청이면 저장하고 피드를 만들고 id 를 돌려준다")
        void savesCreatesFeedAndReturnsIdOnFirstRequest() {
            firstRequest(request);

            CreateWorkoutResponse response = workoutService.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(feedRepository).save(any());
        }

        @Test
        @DisplayName("피드를 만들면 같은 트랜잭션에 fan-out 아웃박스를 남기고 피드 생성 이벤트를 발행한다")
        void publishesFeedCreatedEvent() {
            firstRequest(request);

            workoutService.createWorkout(owner, request);

            verify(feedFanOutOutboxRepository).save(argThat(outbox -> outbox.getFeedId().equals(feedId)));
            verify(eventPublisher).publishEvent(new FeedCreatedEvent(feedId));
        }

        @Test
        @DisplayName("저장 전에 루틴과 종목이 있는지 확인한다")
        void verifiesRoutineAndExercisesBeforeSave() {
            firstRequest(request);

            workoutService.createWorkout(owner, request);

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);
            verify(exerciseRepository).getAllByIdIn(Set.of(exerciseId));
        }

        @Test
        @DisplayName("심박 요약이 없으면 심박을 저장하지 않는다")
        void doesNotSaveHeartRateWhenMissing() {
            firstRequest(request);

            workoutService.createWorkout(owner, request);

            verify(workoutHeartRateRepository, never()).save(any());
        }

        @Test
        @DisplayName("심박 요약이 있으면 심박도 함께 저장한다")
        void savesHeartRateWhenPresent() {
            CreateWorkoutRequest withHeartRate = WorkoutFixture.benchWorkoutRequestWithHeartRate(exerciseId, false);
            firstRequest(withHeartRate);

            workoutService.createWorkout(owner, withHeartRate);

            verify(workoutHeartRateRepository).save(any());
        }

        @Test
        @DisplayName("없는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void routineNotFoundAndNotSaved() {
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            willThrow(new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND))
                    .given(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void exerciseNotFoundAndNotSaved() {
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of());

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            savedWorkoutWithSameClientId();

            CreateWorkoutResponse response = workoutService.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(workoutRepository, never()).save(any());
            verify(feedRepository, never()).save(any());
        }

        @Test
        @DisplayName("같은 clientId 의 기록이 삭제됐으면 WORKOUT_DELETED 예외가 발생한다")
        void workoutDeletedWhenSameClientIdDeleted() {
            savedWorkoutWithSameClientId().delete();

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
            verify(workoutRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("운동 기록을 수정할 때")
    class UpdateWorkout {

        private static final Instant NEW_STARTED_AT = Instant.parse("2026-07-04T09:00:00Z");
        private static final Instant NEW_ENDED_AT = Instant.parse("2026-07-04T09:30:00Z");

        private final UUID newExerciseId = UUID.randomUUID();
        private final UUID newRoutineId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);

        private UpdateWorkoutRequest newContent(Instant startedAt, Instant endedAt) {
            return new UpdateWorkoutRequest(newRoutineId, startedAt, endedAt, 1200,
                    List.of(new UpdateWorkoutRequest.ExerciseRequest(newExerciseId,
                            List.of(new UpdateWorkoutRequest.SetRequest(new BigDecimal("100.00"), 5, null, 60)))));
        }

        @Test
        @DisplayName("소유한 기록을 새 내용으로 교체한다")
        void replacesWithNewContent() {
            workoutExists(workout);
            exercisesExist(newExerciseId);
            UUID clientId = workout.getClientId();

            workoutService.updateWorkout(owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT));

            assertThat(workout.getRoutineId()).isEqualTo(newRoutineId);
            assertThat(workout.getStartedAt()).isEqualTo(NEW_STARTED_AT);
            assertThat(workout.getActiveDuration()).isEqualTo(1200);
            assertThat(workout.exerciseIds()).containsExactly(newExerciseId);
            assertThat(workout.setCount()).isEqualTo(1);
            assertThat(workout.getTotalVolume()).isEqualByComparingTo("500");
            assertThat(workout.getUserId()).isEqualTo(owner);
            assertThat(workout.getClientId()).isEqualTo(clientId);
        }

        @Test
        @DisplayName("피드가 있으면 그 피드 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChangedWhenFeedExists() {
            workoutExists(workout);
            exercisesExist(newExerciseId);
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            workoutService.updateWorkout(owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT));

            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("교체 전에 루틴과 종목이 있는지 확인한다")
        void verifiesRoutineAndExercisesBeforeReplace() {
            workoutExists(workout);
            exercisesExist(newExerciseId);

            workoutService.updateWorkout(owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT));

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(newRoutineId);
            verify(exerciseRepository).getAllByIdIn(Set.of(newExerciseId));
        }

        @Test
        @DisplayName("종료가 시작보다 앞서면 INVALID_REQUEST 예외가 발생하고 기록은 그대로다")
        void invalidRequestWhenEndedBeforeStartedAndUnchanged() {
            workoutExists(workout);
            exercisesExist(newExerciseId);

            assertThatThrownBy(() -> workoutService.updateWorkout(owner, workoutId, newContent(NEW_ENDED_AT, NEW_STARTED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
            assertThat(workout.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noWorkout();

            assertThatThrownBy(() -> workoutService.updateWorkout(owner, workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생하고 기록은 그대로다")
        void forbiddenWhenNotOwnerAndUnchanged() {
            workoutExists(workout);

            assertThatThrownBy(() -> workoutService.updateWorkout(
                    UUID.randomUUID(), workoutId, newContent(NEW_STARTED_AT, NEW_ENDED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
        }
    }

    @Nested
    @DisplayName("운동 기록을 삭제할 때")
    class DeleteWorkout {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());

        @Test
        @DisplayName("삭제하면 deletedAt 이 찍히고 심박 요약을 지운다")
        void marksDeletedAtAndDeletesHeartRate() {
            workoutExists(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            workoutService.deleteWorkout(owner, workoutId);

            assertThat(workout.getDeletedAt()).isNotNull();
            verify(workoutHeartRateRepository).deleteByWorkoutId(workoutId);
        }

        @Test
        @DisplayName("피드가 있으면 알림·댓글 좋아요·댓글·피드 좋아요를 지운 다음에 피드를 지우고 카드 캐시 무효화 이벤트를 발행한다")
        void deletesFeedDependentsThenFeedWhenFeedExists() {
            workoutExists(workout);
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            workoutService.deleteWorkout(owner, workoutId);

            InOrder order = inOrder(
                    notificationRepository, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(notificationRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드가 없으면 피드 삭제를 하지 않는다")
        void skipsFeedDeletionWhenNoFeed() {
            workoutExists(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            workoutService.deleteWorkout(owner, workoutId);

            verify(feedRepository, never()).delete(any());
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noWorkout();

            assertThatThrownBy(() -> workoutService.deleteWorkout(owner, workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생하고 지우지 않는다")
        void forbiddenWhenNotOwnerAndNotDeleted() {
            workoutExists(workout);

            assertThatThrownBy(() -> workoutService.deleteWorkout(UUID.randomUUID(), workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.getDeletedAt()).isNull();
            verify(workoutHeartRateRepository, never()).deleteByWorkoutId(workoutId);
        }
    }
}
