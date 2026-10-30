package com.fitset.api.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.api.workout.dto.CreateWorkoutRequest;
import com.fitset.api.workout.dto.CreateWorkoutResponse;
import com.fitset.api.workout.dto.UpdateWorkoutRequest;
import com.fitset.api.workout.dto.WorkoutDetailResponse;
import com.fitset.api.workout.dto.WorkoutListResponse;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedSharing;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutExerciseSetRepository;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutQueryDslRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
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
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock BlockRepository blockRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks WorkoutService workoutService;

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private void 종목_정보가_있다(UUID exerciseId) {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    private Workout 기록이_있다(Workout workout) {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));

        return workout;
    }

    private void 기록이_없다() {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());
    }

    @Nested
    class 사용자는_운동_기록_목록을_조회할_수_있다 {

        private WorkoutListResponse 조회(int page, int limit) {
            return workoutService.getWorkouts(owner, null, null, null, page, limit);
        }

        private void 조회된_기록이(List<Workout> workouts, boolean hasNext) {
            given(workoutQueryDslRepository.findPage(eq(owner), any(), any(), any(), any()))
                    .willReturn(new SliceImpl<>(workouts, PageRequest.of(0, 20), hasNext));
        }

        @Test
        void 기록이_없으면_빈_목록이다() {
            조회된_기록이(List.of(), false);

            WorkoutListResponse response = 조회(0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 루틴_이름이_붙고_루틴_없는_기록은_비어_있다() {
            Workout fromRoutine = WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(routineId, exerciseId));
            Workout freeWorkout = WorkoutFixture.toWorkout(owner, WorkoutFixture.benchWorkoutRequest(null, exerciseId));
            조회된_기록이(List.of(fromRoutine, freeWorkout), true);
            given(routineRepository.findAllByIdIn(List.of(routineId)))
                    .willReturn(List.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            WorkoutListResponse response = 조회(0, 20);

            assertThat(response.items()).extracting(WorkoutListResponse.WorkoutResponse::routineName)
                    .containsExactly(RoutineFixture.CHEST_TEMPLATE_NAME, null);
            assertThat(response.items()).extracting(WorkoutListResponse.WorkoutResponse::exerciseCount)
                    .containsExactly(1, 1);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 조회(0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_운동_기록_상세를_볼_수_있다 {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        @BeforeEach
        void 종목_근육_매핑은_기본으로_비어_있다() {
            lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
        }

        private WorkoutDetailResponse 조회(UUID viewer) {
            return workoutService.getWorkout(viewer, workoutId);
        }

        private void 종목_정보가_있다() {
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of(bench));
        }

        private void 피드가_없다() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
        }

        private Feed 피드가_있다(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            return feed;
        }

        private void 피드_작성자_프로필이_있다() {
            given(userProfileRepository.findAllByUserIdIn(Set.of(owner)))
                    .willReturn(List.of(UserProfileFixture.profile(owner)));
        }

        @Nested
        class 자기_기록은_늘_볼_수_있다 {

            @Test
            void 존재하지_않는_기록이면_WORKOUT_NOT_FOUND_예외() {
                기록이_없다();

                assertThatThrownBy(() -> 조회(owner))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
            }

            @Test
            void 피드가_없는_기록을_남이_보면_WORKOUT_FORBIDDEN_예외() {
                기록이_있다(workout);
                피드가_없다();

                assertThatThrownBy(() -> 조회(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            }

            @Test
            void 피드가_없으면_소유자에게_종목_이름이_붙은_기록을_피드_없이_돌려준다() {
                기록이_있다(workout);
                피드가_없다();
                종목_정보가_있다();

                WorkoutDetailResponse response = 조회(owner);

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
            void 체중_기록이_있으면_칼로리를_계산한다() {
                기록이_있다(workout);
                피드가_없다();
                종목_정보가_있다();
                given(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                        owner, WorkoutFixture.STARTED_AT))
                        .willReturn(Optional.of(new BodyWeightHistory(owner, new BigDecimal("70"), WorkoutFixture.STARTED_AT)));

                // 3.5 MET x 70kg x 1시간 = 245kcal
                assertThat(조회(owner).calories()).isEqualTo(245);
            }

            @Test
            void 종목별_최고_기록인_세트에_personalRecord_가_표시된다() {
                기록이_있다(workout);
                피드가_없다();
                종목_정보가_있다();
                WorkoutExerciseSet firstSet = workout.getExercises().getFirst().getSets().getFirst();
                given(workoutExerciseSetRepository
                        .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                                owner, bench.getId()))
                        .willReturn(Optional.of(firstSet));

                WorkoutDetailResponse response = 조회(owner);

                assertThat(response.exercises().getFirst().sets())
                        .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                        .containsExactly(true, false);
            }

            @Test
            void 소유자는_숨김_피드여도_최대_심박까지_본다() {
                기록이_있다(workout);
                종목_정보가_있다();
                피드가_있다(FeedVisibility.PUBLIC, true, true);
                피드_작성자_프로필이_있다();
                given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                        .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

                WorkoutDetailResponse response = 조회(owner);

                assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
                assertThat(response.exercises().getFirst().sets()).extracting(WorkoutDetailResponse.SetResponse::weight)
                        .doesNotContainNull();
            }
        }

        @Nested
        class 피드가_공개된_남의_기록을_볼_수_있다 {

            @Test
            void 공개_피드면_남도_볼_수_있고_피드가_함께_온다() {
                기록이_있다(workout);
                종목_정보가_있다();
                Feed feed = FeedFixture.benchFeed(workout);
                given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));
                피드_작성자_프로필이_있다();

                WorkoutDetailResponse response = 조회(stranger);

                assertThat(response.feed().id()).isEqualTo(feed.getId());
                assertThat(response.feed().author().userId()).isEqualTo(owner);
                assertThat(response.feed().likedByMe()).isFalse();
                assertThat(response.feed().comments()).isEmpty();
            }

            @Test
            void 비공개_피드를_남이_보면_FEED_FORBIDDEN_예외() {
                기록이_있다(workout);
                피드가_있다(FeedVisibility.PRIVATE, false, false);

                assertThatThrownBy(() -> 조회(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            }

            @Test
            void 차단_관계면_FEED_NOT_FOUND_예외() {
                기록이_있다(workout);
                피드가_있다(FeedVisibility.PUBLIC, false, false);
                given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

                assertThatThrownBy(() -> 조회(stranger))
                        .isInstanceOf(FitsetErrorResponseException.class)
                        .extracting("errorCode")
                        .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            }

            @Test
            void 무게를_숨긴_피드는_남에게_무게와_1RM_을_가린다() {
                기록이_있다(workout);
                종목_정보가_있다();
                피드가_있다(FeedVisibility.PUBLIC, true, false);
                피드_작성자_프로필이_있다();

                WorkoutDetailResponse response = 조회(stranger);

                assertThat(response.exercises().getFirst().sets())
                        .allSatisfy(set -> {
                            assertThat(set.weight()).isNull();
                            assertThat(set.oneRepMax()).isNull();
                        });
            }

            @Test
            void 심박을_숨긴_피드는_남에게_심박을_주지_않고_조회하지도_않는다() {
                기록이_있다(workout);
                종목_정보가_있다();
                피드가_있다(FeedVisibility.PUBLIC, false, true);
                피드_작성자_프로필이_있다();

                WorkoutDetailResponse response = 조회(stranger);

                assertThat(response.heartRate()).isNull();
                verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
            }

            @Test
            void 심박을_공개한_피드라도_남에게는_최대_심박을_가린다() {
                기록이_있다(workout);
                종목_정보가_있다();
                피드가_있다(FeedVisibility.PUBLIC, false, false);
                피드_작성자_프로필이_있다();
                given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                        .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

                WorkoutDetailResponse response = 조회(stranger);

                assertThat(response.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
                assertThat(response.heartRate().maxBpm()).isNull();
            }
        }
    }

    @Nested
    class 사용자는_운동_기록을_저장할_수_있다 {

        private final CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId);

        private void 처음_보내는_요청이다(CreateWorkoutRequest request) {
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            종목_정보가_있다(exerciseId);
            given(workoutRepository.save(any())).willAnswer(invocation -> {
                Workout workout = invocation.getArgument(0);
                ReflectionTestUtils.setField(workout, "id", workoutId);
                return workout;
            });
        }

        private Workout 같은_clientId_로_이미_저장된_기록이_있다() {
            Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.of(saved));

            return saved;
        }

        @Test
        void 처음_요청이면_저장하고_피드를_만들고_id_를_돌려준다() {
            처음_보내는_요청이다(request);

            CreateWorkoutResponse response = workoutService.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(feedRepository).save(any());
        }

        @Test
        void 저장_전에_루틴과_종목이_있는지_확인한다() {
            처음_보내는_요청이다(request);

            workoutService.createWorkout(owner, request);

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);
            verify(exerciseRepository).getAllByIdIn(Set.of(exerciseId));
        }

        @Test
        void 심박_요약이_없으면_심박을_저장하지_않는다() {
            처음_보내는_요청이다(request);

            workoutService.createWorkout(owner, request);

            verify(workoutHeartRateRepository, never()).save(any());
        }

        @Test
        void 심박_요약이_있으면_심박도_함께_저장한다() {
            CreateWorkoutRequest withHeartRate = WorkoutFixture.benchWorkoutRequestWithHeartRate(exerciseId, false);
            처음_보내는_요청이다(withHeartRate);

            workoutService.createWorkout(owner, withHeartRate);

            verify(workoutHeartRateRepository).save(any());
        }

        @Test
        void 없는_루틴이면_ROUTINE_NOT_FOUND_예외이고_저장하지_않는다() {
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
        void 없는_종목이_있으면_EXERCISE_NOT_FOUND_예외이고_저장하지_않는다() {
            given(workoutRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of());

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_가_있으면_저장하지_않고_기존_id_를_돌려준다() {
            같은_clientId_로_이미_저장된_기록이_있다();

            CreateWorkoutResponse response = workoutService.createWorkout(owner, request);

            assertThat(response.workoutId()).isEqualTo(workoutId);
            verify(workoutRepository, never()).save(any());
            verify(feedRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_의_기록이_삭제됐으면_WORKOUT_DELETED_예외() {
            같은_clientId_로_이미_저장된_기록이_있다().delete();

            assertThatThrownBy(() -> workoutService.createWorkout(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
            verify(workoutRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_운동_기록을_수정할_수_있다 {

        private static final Instant NEW_STARTED_AT = Instant.parse("2026-07-04T09:00:00Z");
        private static final Instant NEW_ENDED_AT = Instant.parse("2026-07-04T09:30:00Z");

        private final UUID newExerciseId = UUID.randomUUID();
        private final UUID newRoutineId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);

        private UpdateWorkoutRequest 새_내용(Instant startedAt, Instant endedAt) {
            return new UpdateWorkoutRequest(newRoutineId, startedAt, endedAt, 1200,
                    List.of(new UpdateWorkoutRequest.ExerciseRequest(newExerciseId,
                            List.of(new UpdateWorkoutRequest.SetRequest(new BigDecimal("100.00"), 5, null, 60)))));
        }

        @Test
        void 소유한_기록을_새_내용으로_교체한다() {
            기록이_있다(workout);
            종목_정보가_있다(newExerciseId);
            UUID clientId = workout.getClientId();

            workoutService.updateWorkout(owner, workoutId, 새_내용(NEW_STARTED_AT, NEW_ENDED_AT));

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
        void 교체_전에_루틴과_종목이_있는지_확인한다() {
            기록이_있다(workout);
            종목_정보가_있다(newExerciseId);

            workoutService.updateWorkout(owner, workoutId, 새_내용(NEW_STARTED_AT, NEW_ENDED_AT));

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(newRoutineId);
            verify(exerciseRepository).getAllByIdIn(Set.of(newExerciseId));
        }

        @Test
        void 종료가_시작보다_앞서면_INVALID_REQUEST_예외이고_기록은_그대로다() {
            기록이_있다(workout);
            종목_정보가_있다(newExerciseId);

            assertThatThrownBy(() -> workoutService.updateWorkout(owner, workoutId, 새_내용(NEW_ENDED_AT, NEW_STARTED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
            assertThat(workout.getStartedAt()).isEqualTo(WorkoutFixture.STARTED_AT);
        }

        @Test
        void 존재하지_않는_기록이면_WORKOUT_NOT_FOUND_예외() {
            기록이_없다();

            assertThatThrownBy(() -> workoutService.updateWorkout(owner, workoutId, 새_내용(NEW_STARTED_AT, NEW_ENDED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외이고_기록은_그대로다() {
            기록이_있다(workout);

            assertThatThrownBy(() -> workoutService.updateWorkout(
                    UUID.randomUUID(), workoutId, 새_내용(NEW_STARTED_AT, NEW_ENDED_AT)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.exerciseIds()).containsExactly(exerciseId);
        }
    }

    @Nested
    class 사용자는_운동_기록을_삭제할_수_있다 {

        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());

        @Test
        void 삭제하면_deletedAt_이_찍히고_심박_요약을_지운다() {
            기록이_있다(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            workoutService.deleteWorkout(owner, workoutId);

            assertThat(workout.getDeletedAt()).isNotNull();
            verify(workoutHeartRateRepository).deleteByWorkoutId(workoutId);
        }

        @Test
        void 피드가_있으면_알림_댓글_좋아요_댓글_피드_좋아요를_지운_다음에_피드를_지운다() {
            기록이_있다(workout);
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
        }

        @Test
        void 피드가_없으면_피드_삭제를_하지_않는다() {
            기록이_있다(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            workoutService.deleteWorkout(owner, workoutId);

            verify(feedRepository, never()).delete(any());
        }

        @Test
        void 존재하지_않는_기록이면_WORKOUT_NOT_FOUND_예외() {
            기록이_없다();

            assertThatThrownBy(() -> workoutService.deleteWorkout(owner, workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외이고_지우지_않는다() {
            기록이_있다(workout);

            assertThatThrownBy(() -> workoutService.deleteWorkout(UUID.randomUUID(), workoutId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.getDeletedAt()).isNull();
            verify(workoutHeartRateRepository, never()).deleteByWorkoutId(workoutId);
        }
    }
}
