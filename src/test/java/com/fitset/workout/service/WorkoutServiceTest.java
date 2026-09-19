package com.fitset.workout.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.PageSlice;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.component.ExerciseSetHistoryFinder;
import com.fitset.workout.component.PersonalRecordFinder;
import com.fitset.workout.component.WorkoutFinder;
import com.fitset.workout.component.WorkoutManager;
import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.component.WorkoutTemplateValidator;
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
    WorkoutFinder workoutFinder;

    @Mock
    WorkoutTemplateValidator workoutTemplateValidator;

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    ExerciseValidator exerciseValidator;

    @Mock
    WorkoutManager workoutManager;

    @Mock
    PersonalRecordFinder personalRecordFinder;

    @Mock
    ExerciseSetHistoryFinder exerciseSetHistoryFinder;

    @InjectMocks
    WorkoutService service;

    private Exercise 종목() {
        return ExerciseFixture.exercisesOf(List.of(UUID.randomUUID())).getFirst();
    }

    private Workout 운동_기록(UUID ownerId, UUID workoutTemplateId) {
        return WorkoutFixture.benchWorkout(ownerId, workoutTemplateId, 종목());
    }

    private NewWorkout 커밋(UUID ownerId, UUID workoutTemplateId) {
        return WorkoutFixture.benchNewWorkout(ownerId, workoutTemplateId, 종목());
    }

    @Nested
    class 사용자는_본인_운동_기록_목록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_그대로_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            PageSlice<Workout> found = new PageSlice<>(List.of(운동_기록(ownerId, null)), true);
            given(workoutFinder.findPageOwnedBy(eq(ownerId), any(), any())).willReturn(found);

            // when
            PageSlice<Workout> page = service.getWorkouts(ownerId, null, 0, 20);

            // then
            assertThat(page).isSameAs(found);
        }

        // 달 표기를 해석하는 곳은 서비스 하나다.
        @Test
        void 달을_주면_그_달로_찾는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutFinder.findPageOwnedBy(eq(ownerId), any(), any()))
                    .willReturn(new PageSlice<>(List.of(), false));

            // when
            service.getWorkouts(ownerId, "2026-07", 0, 20);

            // then
            ArgumentCaptor<WorkoutMonth> captor = ArgumentCaptor.forClass(WorkoutMonth.class);
            then(workoutFinder).should().findPageOwnedBy(eq(ownerId), captor.capture(), any());
            assertThat(captor.getValue().startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        void 달_표기가_어긋나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> service.getWorkouts(UUID.randomUUID(), "2026년 7월", 0, 20))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_종목별_세트_기록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_그대로_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            UUID exerciseId = UUID.randomUUID();
            PageSlice<ExerciseSetHistory> found = new PageSlice<>(List.of(new ExerciseSetHistory(
                    UUID.randomUUID(), Instant.now(), 0, null, 10, null, 60)), true);
            given(exerciseSetHistoryFinder.findPageOwnedBy(eq(ownerId), eq(exerciseId), any())).willReturn(found);

            // when
            PageSlice<ExerciseSetHistory> page = service.getExerciseSetHistories(ownerId, exerciseId, 0, 20);

            // then
            assertThat(page).isSameAs(found);
        }

        @Test
        void limit_이_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() ->
                    service.getExerciseSetHistories(UUID.randomUUID(), UUID.randomUUID(), 0, 101))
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
    class 사용자는_본인_운동_기록_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_운동_기록을_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 운동_기록(ownerId, null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when & then
            assertThat(service.getWorkout(ownerId, UUID.randomUUID())).isSameAs(workout);
        }

        @Test
        void 타인의_운동_기록이면_WORKOUT_FORBIDDEN_예외() {
            // given
            Workout workout = 운동_기록(UUID.randomUUID(), null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when & then
            assertThatThrownBy(() -> service.getWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_운동_기록을_커밋할_수_있다 {

        @Test
        void workoutTemplateId가_없어도_커밋할_수_있다() {
            // given
            UUID ownerId = UUID.randomUUID();
            NewWorkout command = 커밋(ownerId, null);

            // when
            service.createWorkout(command);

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
                    service.createWorkout(커밋(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이어도_그대로_시작할_수_있다() {
            // given
            UUID ownerId = UUID.randomUUID();
            NewWorkout command = 커밋(ownerId, UUID.randomUUID());

            // when & then — 루틴은 존재만 확인하고 소유자는 보지 않는다
            assertThatCode(() -> service.createWorkout(command)).doesNotThrowAnyException();
        }

        @Test
        void 유효한_요청이면_저장하고_만들어진_식별자를_돌려준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            UUID workoutId = UUID.randomUUID();
            NewWorkout command = 커밋(ownerId, null);
            given(workoutManager.save(command)).willReturn(workoutId);

            // when & then
            assertThat(service.createWorkout(command).id()).isEqualTo(workoutId);
        }

        @Test
        void 저장_전후의_최고_기록_세트를_견준다() {
            // given
            UUID ownerId = UUID.randomUUID();
            NewWorkout command = 커밋(ownerId, null);
            given(exerciseReader.readAllByIds(command.exerciseIds()))
                    .willReturn(ExerciseFixture.exercisesOf(command.exerciseIds()));

            // when
            service.createWorkout(command);

            // then
            then(personalRecordFinder).should(times(2)).findAllOwnedBy(eq(ownerId), any());
        }
    }

    @Nested
    class 사용자는_운동_기록을_전체_수정할_수_있다 {

        @Test
        void 타인의_운동_기록이면_소유자_검증에서_먼저_막는다() {
            // given
            Workout workout = 운동_기록(UUID.randomUUID(), null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when & then
            NewWorkout newWorkout = 커밋(UUID.randomUUID(), null);

            assertThatThrownBy(() -> service.updateWorkout(UUID.randomUUID(), UUID.randomUUID(), newWorkout))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
            then(workoutManager).shouldHaveNoInteractions();
        }

        @Test
        void 소유자가_요청하면_기존_운동_기록을_교체본으로_바꿔_저장한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 운동_기록(ownerId, null);
            NewWorkout newWorkout = 커밋(ownerId, null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when
            service.updateWorkout(ownerId, UUID.randomUUID(), newWorkout);

            // then
            then(workoutManager).should().update(workout.id(), newWorkout);
        }
    }

    @Nested
    class 사용자는_운동_기록을_삭제할_수_있다 {

        @Test
        void 타인의_운동_기록이면_WORKOUT_FORBIDDEN_예외() {
            // given
            Workout workout = 운동_기록(UUID.randomUUID(), null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when & then
            assertThatThrownBy(() -> service.deleteWorkout(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_운동_기록이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Workout workout = 운동_기록(ownerId, null);
            given(workoutFinder.read(any())).willReturn(workout);

            // when
            service.deleteWorkout(ownerId, UUID.randomUUID());

            // then
            then(workoutManager).should().delete(workout);
        }
    }
}
