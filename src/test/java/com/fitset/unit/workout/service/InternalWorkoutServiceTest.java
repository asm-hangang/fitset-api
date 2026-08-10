package com.fitset.unit.workout.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.user.service.UserService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercisePlan;
import com.fitset.workout.domain.WorkoutSet;
import com.fitset.workout.domain.WorkoutSetPlan;
import com.fitset.workout.dto.InternalExerciseSetResponse;
import com.fitset.workout.dto.InternalWorkoutSessionResponse;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workout.repository.WorkoutRepository.WorkoutCounts;
import com.fitset.workout.service.InternalWorkoutService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InternalWorkoutServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String SLUG = "barbell-bench-press";
    private static final LocalDate FROM = LocalDate.of(2026, 7, 1);
    private static final LocalDate TO = LocalDate.of(2026, 7, 31);

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    UserService userService;

    @Mock
    ExerciseQueryService exerciseQueryService;

    @InjectMocks
    InternalWorkoutService service;

    @Captor
    ArgumentCaptor<Instant> sinceCaptor;

    private static Exercise 벤치프레스() {
        return Exercise.create("바벨 벤치프레스", SLUG, Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS,
                Equipment.create("barbell", "바벨"), List.of(new Instruction(1, "벤치에 누워 바를 잡는다.")));
    }

    /** 세트 2개(orderIndex 0·1)를 가진 세션을 만든다. */
    private static Workout 세션(String startedAt) {
        return Workout.create(USER_ID, null, Instant.parse(startedAt), Instant.parse(startedAt).plusSeconds(3600),
                3600, List.of(new WorkoutExercisePlan(벤치프레스(), List.of(
                        new WorkoutSetPlan(new BigDecimal("60.00"), 10, 45, 90),
                        new WorkoutSetPlan(new BigDecimal("60.00"), 8, 40, 0)))));
    }

    private static List<WorkoutSet> 세트들(Workout workout) {
        return workout.getExercises().getFirst().getSets();
    }

    /** 세션 요약은 식별자로 집계를 맞춰야 해서 JPA 가 채우는 id 를 목으로 대신한다. */
    private static Workout 요약세션(UUID id, String startedAt) {
        Workout workout = mock(Workout.class);
        given(workout.getId()).willReturn(id);
        given(workout.getStartedAt()).willReturn(Instant.parse(startedAt));
        return workout;
    }

    private static WorkoutCounts 집계(UUID workoutId, long exerciseCount, long setCount) {
        WorkoutCounts counts = mock(WorkoutCounts.class);
        given(counts.getWorkoutId()).willReturn(workoutId);
        given(counts.getExerciseCount()).willReturn(exerciseCount);
        given(counts.getSetCount()).willReturn(setCount);
        return counts;
    }

    @Nested
    class AI_서버는_최근_세션을_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
                    .given(userService).verifyUserExists(USER_ID);

            // when & then
            assertThatThrownBy(() -> service.getRecentWorkouts(USER_ID, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        void days를_생략하면_최근_14일을_조회한다() {
            // given
            given(workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(eq(USER_ID), any()))
                    .willReturn(List.of());
            Instant before = Instant.now();

            // when
            service.getRecentWorkouts(USER_ID, null);

            // then
            then(workoutRepository).should()
                    .findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(eq(USER_ID), sinceCaptor.capture());
            assertThat(sinceCaptor.getValue())
                    .isBetween(before.minus(14, ChronoUnit.DAYS), Instant.now().minus(14, ChronoUnit.DAYS));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 90})
        void days가_1_이상_90_이하면_통과한다(int days) {
            // given
            given(workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(eq(USER_ID), any()))
                    .willReturn(List.of());

            // when & then
            assertThatCode(() -> service.getRecentWorkouts(USER_ID, days)).doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, 91})
        void days가_범위를_벗어나면_INVALID_REQUEST_예외(int days) {
            // when & then
            assertThatThrownBy(() -> service.getRecentWorkouts(USER_ID, days))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class AI_서버는_종목별_수행_세트를_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
                    .given(userService).verifyUserExists(USER_ID);

            // when & then
            assertThatThrownBy(() -> service.getExerciseSets(USER_ID, SLUG, FROM, TO, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 기록_0건과_구분되도록_존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseQueryService).getExerciseEntityBySlug(SLUG);

            // when & then
            assertThatThrownBy(() -> service.getExerciseSets(USER_ID, SLUG, FROM, TO, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 최신순으로_자른_세트를_세션_시작시각과_세트_순서_오름차순으로_되돌린다() {
            // given
            Workout 이른세션 = 세션("2026-07-04T09:00:00Z");
            Workout 늦은세션 = 세션("2026-07-25T09:00:00Z");
            given(workoutRepository.findSetsByUserIdAndExerciseSlug(any(), any(), any(), any(), any()))
                    .willReturn(List.of(
                            세트들(늦은세션).get(1), 세트들(늦은세션).get(0),
                            세트들(이른세션).get(1), 세트들(이른세션).get(0)));

            // when
            List<InternalExerciseSetResponse> responses = service.getExerciseSets(USER_ID, SLUG, FROM, TO, null);

            // then
            assertThat(responses)
                    .extracting(InternalExerciseSetResponse::performedAt, InternalExerciseSetResponse::orderIndex)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple(Instant.parse("2026-07-04T09:00:00Z"), 0),
                            org.assertj.core.groups.Tuple.tuple(Instant.parse("2026-07-04T09:00:00Z"), 1),
                            org.assertj.core.groups.Tuple.tuple(Instant.parse("2026-07-25T09:00:00Z"), 0),
                            org.assertj.core.groups.Tuple.tuple(Instant.parse("2026-07-25T09:00:00Z"), 1));
        }

        @Test
        void limit이_상한_2000을_넘으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> service.getExerciseSets(USER_ID, SLUG, FROM, TO, 2001))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class AI_서버는_세션_요약을_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.USER_NOT_FOUND))
                    .given(userService).verifyUserExists(USER_ID);

            // when & then
            assertThatThrownBy(() -> service.getWorkoutSessions(USER_ID, FROM, TO, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 세션이_없으면_집계_쿼리를_돌리지_않고_빈_목록을_반환한다() {
            // given
            given(workoutRepository
                            .findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                                    any(), any(), any(), any()))
                    .willReturn(List.of());

            // when
            List<InternalWorkoutSessionResponse> responses = service.getWorkoutSessions(USER_ID, FROM, TO, null);

            // then
            assertThat(responses).isEmpty();
            then(workoutRepository).should(never()).countExercisesAndSetsByWorkoutIds(any());
        }

        @Test
        void 최신순으로_자른_세션을_시작시각_오름차순으로_되돌린다() {
            // given
            UUID 늦은세션Id = UUID.randomUUID();
            UUID 이른세션Id = UUID.randomUUID();
            List<Workout> 최신순_세션 = List.of(
                    요약세션(늦은세션Id, "2026-07-25T09:00:00Z"),
                    요약세션(이른세션Id, "2026-07-04T09:00:00Z"));
            List<WorkoutCounts> 집계들 = List.of(집계(늦은세션Id, 3, 12), 집계(이른세션Id, 2, 8));
            given(workoutRepository
                            .findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                                    any(), any(), any(), any()))
                    .willReturn(최신순_세션);
            given(workoutRepository.countExercisesAndSetsByWorkoutIds(any())).willReturn(집계들);

            // when
            List<InternalWorkoutSessionResponse> responses = service.getWorkoutSessions(USER_ID, FROM, TO, null);

            // then
            assertThat(responses)
                    .extracting(InternalWorkoutSessionResponse::id)
                    .containsExactly(이른세션Id, 늦은세션Id);
        }

        @Test
        void 종목이_없어_집계에_안_잡힌_세션은_0으로_채운다() {
            // given
            UUID 빈세션Id = UUID.randomUUID();
            UUID 기록된세션Id = UUID.randomUUID();
            List<Workout> 최신순_세션 = List.of(
                    요약세션(기록된세션Id, "2026-07-25T09:00:00Z"),
                    요약세션(빈세션Id, "2026-07-04T09:00:00Z"));
            List<WorkoutCounts> 집계들 = List.of(집계(기록된세션Id, 3, 12));
            given(workoutRepository
                            .findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                                    any(), any(), any(), any()))
                    .willReturn(최신순_세션);
            given(workoutRepository.countExercisesAndSetsByWorkoutIds(any())).willReturn(집계들);

            // when
            List<InternalWorkoutSessionResponse> responses = service.getWorkoutSessions(USER_ID, FROM, TO, null);

            // then
            assertThat(responses.getFirst().exerciseCount()).isZero();
            assertThat(responses.getFirst().setCount()).isZero();
            assertThat(responses.getLast().exerciseCount()).isEqualTo(3);
            assertThat(responses.getLast().setCount()).isEqualTo(12);
        }

        @Test
        void limit이_상한_1000을_넘으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> service.getWorkoutSessions(USER_ID, FROM, TO, 1001))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
