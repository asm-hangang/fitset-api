package com.fitset.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.CursorSlice;
import com.fitset.exercise.ExerciseReader;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.WorkoutTemplateValidator;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutServiceTest {

    @Mock
    WorkoutReader workoutReader;

    @Mock
    WorkoutFinder workoutFinder;

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    WorkoutTemplateValidator workoutTemplateValidator;

    @Mock
    WorkoutManager workoutManager;

    @InjectMocks
    WorkoutService service;

    private Exercise 종목() {
        return ExerciseFixture.exercisesOf(List.of(UUID.randomUUID())).getFirst();
    }

    private Workout 세션(UUID ownerId, UUID workoutTemplateId) {
        return WorkoutFixture.benchWorkout(ownerId, workoutTemplateId, 종목());
    }

    private void 저장은_받은_애그리거트를_돌려준다() {
        given(workoutManager.save(any())).willAnswer(returnsFirstArg());
    }

    @Nested
    class 사용자는_본인_세션_목록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_그대로_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            CursorSlice<Workout> found =
                    new CursorSlice<>(List.of(세션(ownerId, null)), true, "다음커서");
            given(workoutFinder.findPageOwnedBy(eq(ownerId), any(), any())).willReturn(found);

            // when
            CursorSlice<Workout> page = service.getWorkouts(ownerId, null, null, 20);

            // then
            assertThat(page).isSameAs(found);
        }

        // 달 표기를 해석하는 곳은 서비스 하나다.
        @Test
        void 달을_주면_그_달로_찾는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutFinder.findPageOwnedBy(eq(ownerId), any(), any()))
                    .willReturn(new CursorSlice<>(List.of(), false, null));

            // when
            service.getWorkouts(ownerId, "2026-07", null, 20);

            // then
            ArgumentCaptor<WorkoutMonth> captor = ArgumentCaptor.forClass(WorkoutMonth.class);
            then(workoutFinder).should().findPageOwnedBy(eq(ownerId), captor.capture(), any());
            assertThat(captor.getValue().startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        void 달_표기가_어긋나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> service.getWorkouts(UUID.randomUUID(), "2026년 7월", null, 20))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_월별_운동_달력을_조회할_수_있다 {

        // 집계는 DB 가 한다. 서비스는 달 범위만 정해 넘긴다.
        @Test
        void 그_달의_날짜별_집계를_그대로_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutCalendarDay day = new WorkoutCalendarDay(LocalDate.of(2026, 7, 3), 1, 3600);
            given(workoutFinder.findCalendarOwnedBy(eq(ownerId), any()))
                    .willReturn(List.of(day));

            // when
            List<WorkoutCalendarDay> days = service.getWorkoutCalendar(ownerId, "2026-07");

            // then
            assertThat(days).containsExactly(day);
        }

        @Test
        void KST_기준으로_달_범위를_넘긴다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutFinder.findCalendarOwnedBy(eq(ownerId), any())).willReturn(List.of());

            // when
            service.getWorkoutCalendar(ownerId, "2026-07");

            // then
            ArgumentCaptor<WorkoutMonth> captor = ArgumentCaptor.forClass(WorkoutMonth.class);
            then(workoutFinder).should().findCalendarOwnedBy(eq(ownerId), captor.capture());
            assertThat(captor.getValue().startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
            assertThat(captor.getValue().endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        void 달_표기가_어긋나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> service.getWorkoutCalendar(UUID.randomUUID(), "2026년 7월"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_본인_세션_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_세션을_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 세션(ownerId, null);
            given(workoutReader.read(any())).willReturn(workout);

            // when & then
            assertThat(service.getWorkout(ownerId, UUID.randomUUID())).isSameAs(workout);
        }

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            Workout workout = 세션(UUID.randomUUID(), null);
            given(workoutReader.read(any())).willReturn(workout);

            // when & then
            assertThatThrownBy(() -> service.getWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
            then(exerciseReader).shouldHaveNoInteractions();
        }
    }

    @Nested
    class 사용자는_세션을_커밋할_수_있다 {

        @Test
        void 존재하지_않는_exerciseId면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseReader.readAllByIds(anyCollection()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.readExercises(List.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
            then(workoutManager).shouldHaveNoInteractions();
        }

        @Test
        void workoutTemplateId가_없어도_커밋할_수_있다() {
            // given
            저장은_받은_애그리거트를_돌려준다();

            // when
            service.createWorkout(세션(UUID.randomUUID(), null));

            // then — 지정하지 않은 루틴을 검증할지는 WorkoutTemplateValidator 가 판단한다
            then(workoutTemplateValidator).should().verifyExistsIfPresent(null);
        }

        @Test
        void 존재하지_않는_routineId면_ROUTINE_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.ROUTINE_NOT_FOUND))
                    .given(workoutTemplateValidator).verifyExistsIfPresent(any());

            // when & then
            assertThatThrownBy(() ->
                    service.createWorkout(세션(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이어도_그대로_시작할_수_있다() {
            // given
            저장은_받은_애그리거트를_돌려준다();

            // when & then — 루틴은 존재만 확인하고 소유자는 보지 않는다
            assertThatCode(() ->
                    service.createWorkout(세션(UUID.randomUUID(), UUID.randomUUID())))
                    .doesNotThrowAnyException();
        }

        @Test
        void 유효한_요청이면_그대로_저장하고_돌려준다() {
            // given
            저장은_받은_애그리거트를_돌려준다();
            Workout workout = 세션(UUID.randomUUID(), null);

            // when
            Workout created = service.createWorkout(workout);

            // then
            then(workoutManager).should().save(workout);
            assertThat(created).isSameAs(workout);
        }
    }

    @Nested
    class 사용자는_세션을_전체_수정할_수_있다 {

        @Test
        void 타인의_세션이면_소유자_검증에서_먼저_막는다() {
            // given
            Workout workout = 세션(UUID.randomUUID(), null);
            given(workoutReader.read(any())).willReturn(workout);

            // when & then
            Workout replacement = 세션(UUID.randomUUID(), null);

            // when & then
            assertThatThrownBy(() -> service.replaceWorkout(UUID.randomUUID(), UUID.randomUUID(), replacement))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
            then(workoutManager).shouldHaveNoInteractions();
        }

        // 저장되는 것은 교체본이 아니라, 교체본을 받아들인 기존 세션이다
        @Test
        void 소유자가_요청하면_기존_세션을_교체본으로_바꿔_저장한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 세션(ownerId, null);
            Workout replacement = 세션(ownerId, null);
            given(workoutReader.read(any())).willReturn(workout);
            저장은_받은_애그리거트를_돌려준다();

            // when
            Workout replaced = service.replaceWorkout(ownerId, UUID.randomUUID(), replacement);

            // then
            then(workoutManager).should().save(replaced);
            assertThat(replaced.userId()).isEqualTo(workout.userId());
            assertThat(replaced.exerciseIds()).isEqualTo(replacement.exerciseIds());
        }
    }

    @Nested
    class 사용자는_세션을_삭제할_수_있다 {

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            Workout workout = 세션(UUID.randomUUID(), null);
            given(workoutReader.read(any())).willReturn(workout);

            // when & then
            assertThatThrownBy(() -> service.deleteWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_세션이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 세션(ownerId, null);
            given(workoutReader.read(any())).willReturn(workout);

            // when
            service.deleteWorkout(ownerId, UUID.randomUUID());

            // then
            then(workoutManager).should().delete(workout);
        }
    }
}
