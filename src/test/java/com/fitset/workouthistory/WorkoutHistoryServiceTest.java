package com.fitset.workouthistory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutExerciseHistory;
import com.fitset.workouthistory.domain.WorkoutExerciseSetHistory;
import com.fitset.workouthistory.dto.WorkoutCalendarDayResponse;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerExerciseRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerSetRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryDetailResponse;
import com.fitset.workouthistory.dto.WorkoutHistorySummaryResponse;
import com.fitset.workouttemplate.WorkoutTemplateValidator;
import java.math.BigDecimal;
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
class WorkoutHistoryServiceTest {

    @Mock
    WorkoutHistoryReader workoutHistoryReader;

    @Mock
    WorkoutHistoryFinder workoutHistoryFinder;

    @Mock
    WorkoutHistoryRepository workoutHistoryRepository;

    @Mock
    ExerciseReader exerciseReader;

    @Mock
    WorkoutTemplateValidator workoutTemplateValidator;

    @InjectMocks
    WorkoutHistoryService service;

    private WorkoutHistoryCommitRequest request(UUID exerciseId) {
        return request(null, exerciseId);
    }

    private WorkoutHistoryCommitRequest request(UUID workoutTemplateId, UUID exerciseId) {
        return new WorkoutHistoryCommitRequest(
                workoutTemplateId,
                Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"),
                3600,
                List.of(new InnerExerciseRequest(
                        exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90)))));
    }

    private WorkoutHistory workoutHistoryOf(UUID ownerId, UUID workoutTemplateId) {
        WorkoutHistory workoutHistory = WorkoutHistory.create(ownerId, workoutTemplateId, Instant.parse("2026-07-03T09:00:00Z"),
                Instant.parse("2026-07-03T10:05:00Z"), 3600);
        WorkoutExerciseHistory exercise = workoutHistory.addExercise(UUID.randomUUID());
        exercise.addSet(new BigDecimal("60.00"), 10, 45, 90);
        exercise.addSet(new BigDecimal("60.00"), 8, 40, 0);
        return workoutHistory;
    }

    private void 종목_조회_스텁() {
        given(exerciseReader.readAllByIds(anyCollection()))
                .willAnswer(call -> ExerciseFixture.exerciseMapOf(call.getArgument(0)));
    }

    @Nested
    class 사용자는_본인_세션_목록을_조회할_수_있다 {

        @Test
        void 찾아온_페이지를_요약으로_바꿔_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryFinder.findPageOwnedBy(eq(ownerId), any(), any()))
                    .willReturn(new CursorSlice<>(
                            List.of(workoutHistoryOf(ownerId, null), workoutHistoryOf(ownerId, null)), true, "다음커서"));

            // when
            CursorSlice<WorkoutHistorySummaryResponse> page = service.getWorkoutHistories(ownerId, null, null, 20);

            // then
            assertThat(page.items()).hasSize(2);
            assertThat(page.items().getFirst().activeDurationSeconds()).isEqualTo(3600);
            assertThat(page.hasNext()).isTrue();
            assertThat(page.lastCursor()).isEqualTo("다음커서");
        }

        @Test
        void 세션이_없으면_빈_페이지를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryFinder.findPageOwnedBy(eq(ownerId), any(), any()))
                    .willReturn(new CursorSlice<>(List.of(), false, null));

            // when
            CursorSlice<WorkoutHistorySummaryResponse> page = service.getWorkoutHistories(ownerId, null, null, 20);

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.hasNext()).isFalse();
        }
    }

    @Nested
    class 사용자는_월별_운동_달력을_조회할_수_있다 {

        @Test
        void 그_달의_세션을_날짜별_집계로_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryRepository.findAllByUserIdInRange(eq(ownerId), any(), any()))
                    .willReturn(List.of(workoutHistoryOf(ownerId, null)));

            // when
            List<WorkoutCalendarDayResponse> days = service.getWorkoutCalendar(ownerId, "2026-07");

            // then
            assertThat(days).hasSize(1);
            assertThat(days.getFirst().date()).isEqualTo(LocalDate.of(2026, 7, 3));
            assertThat(days.getFirst().workoutCount()).isEqualTo(1);
        }

        @Test
        void KST_기준으로_달_범위를_넘긴다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryRepository.findAllByUserIdInRange(eq(ownerId), any(), any())).willReturn(List.of());

            // when
            service.getWorkoutCalendar(ownerId, "2026-07");

            // then
            then(workoutHistoryRepository).should().findAllByUserIdInRange(
                    ownerId, Instant.parse("2026-06-30T15:00:00Z"), Instant.parse("2026-07-31T15:00:00Z"));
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
        void 소유자가_요청하면_종목과_세트를_담아_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryReader.read(any())).willReturn(workoutHistoryOf(ownerId, null));
            종목_조회_스텁();

            // when
            WorkoutHistoryDetailResponse response = service.getWorkoutHistory(ownerId, UUID.randomUUID());

            // then
            assertThat(response.exercises()).hasSize(1);
            assertThat(response.exercises().getFirst().sets()).hasSize(2);
        }

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            given(workoutHistoryReader.read(any())).willReturn(workoutHistoryOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() -> service.getWorkoutHistory(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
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
            assertThatThrownBy(() -> service.createWorkoutHistory(UUID.randomUUID(), request(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void workoutTemplateId가_없어도_커밋할_수_있다() {
            // given
            종목_조회_스텁();

            // when
            service.createWorkoutHistory(UUID.randomUUID(), request(UUID.randomUUID()));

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
                    service.createWorkoutHistory(UUID.randomUUID(), request(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이어도_그대로_시작할_수_있다() {
            // given
            종목_조회_스텁();

            // when & then — 루틴은 존재만 확인하고 소유자는 보지 않는다
            assertThatCode(() ->
                    service.createWorkoutHistory(UUID.randomUUID(), request(UUID.randomUUID(), UUID.randomUUID())))
                    .doesNotThrowAnyException();
        }

        @Test
        void 유효한_요청이면_로그인_사용자를_소유자로_저장하고_상세를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            WorkoutHistoryDetailResponse response = service.createWorkoutHistory(ownerId, request(UUID.randomUUID()));

            // then
            ArgumentCaptor<WorkoutHistory> captor = ArgumentCaptor.forClass(WorkoutHistory.class);
            then(workoutHistoryRepository).should().save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(ownerId);
            assertThat(response.activeDurationSeconds()).isEqualTo(3600);
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
        }

        @Test
        void 루틴으로_시작한_세션이면_routineId를_보존한다() {
            // given
            UUID workoutTemplateId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            WorkoutHistoryDetailResponse response =
                    service.createWorkoutHistory(UUID.randomUUID(), request(workoutTemplateId, UUID.randomUUID()));

            // then
            assertThat(response.routineId()).isEqualTo(workoutTemplateId);
        }
    }

    @Nested
    class 사용자는_세션을_전체_수정할_수_있다 {

        @Test
        void 타인의_세션이면_소유자_검증에서_먼저_막는다() {
            // given
            given(workoutHistoryReader.read(any())).willReturn(workoutHistoryOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() ->
                    service.replaceWorkoutHistory(UUID.randomUUID(), UUID.randomUUID(), request(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
            then(exerciseReader).shouldHaveNoInteractions();
        }

        @Test
        void 소유자가_요청하면_스냅샷을_통째로_교체한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryReader.read(any())).willReturn(workoutHistoryOf(ownerId, null));
            종목_조회_스텁();

            // when
            WorkoutHistoryDetailResponse response =
                    service.replaceWorkoutHistory(ownerId, UUID.randomUUID(), request(UUID.randomUUID()));

            // then
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
            then(workoutHistoryRepository).should().flush();
        }
    }

    @Nested
    class 사용자는_세션을_삭제할_수_있다 {

        @Test
        void 타인의_세션이면_WORKOUT_FORBIDDEN_예외() {
            // given
            given(workoutHistoryReader.read(any())).willReturn(workoutHistoryOf(UUID.randomUUID(), null));

            // when & then
            assertThatThrownBy(() -> service.deleteWorkoutHistory(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_세션이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutHistory workoutHistory = workoutHistoryOf(ownerId, null);
            given(workoutHistoryReader.read(any())).willReturn(workoutHistory);

            // when
            service.deleteWorkoutHistory(ownerId, UUID.randomUUID());

            // then
            then(workoutHistoryRepository).should().delete(workoutHistory);
        }
    }

    @Nested
    class 세트_실측값은_종목_타입과_무관하게_0_이상이면_된다 {

        @Test
        void 보내지_않은_측정값은_0으로_채운다() {
            // given
            종목_조회_스텁();
            WorkoutHistoryCommitRequest request = new WorkoutHistoryCommitRequest(null, Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"), 300, List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(null, null, null, null)))));

            // when
            service.createWorkoutHistory(UUID.randomUUID(), request);

            // then
            ArgumentCaptor<WorkoutHistory> captor = ArgumentCaptor.forClass(WorkoutHistory.class);
            then(workoutHistoryRepository).should().save(captor.capture());
            WorkoutExerciseSetHistory stored = captor.getValue().getExercises().getFirst().getSets().getFirst();
            assertThat(stored.getWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(stored.getReps()).isZero();
            assertThat(stored.getDuration()).isZero();
            assertThat(stored.getRest()).isZero();
        }

        @Test
        void 종목_타입에_맞지_않는_측정값만_보내도_통과한다() {
            // given
            종목_조회_스텁();
            WorkoutHistoryCommitRequest request = new WorkoutHistoryCommitRequest(null, Instant.parse("2026-07-03T09:00:00Z"),
                    Instant.parse("2026-07-03T10:05:00Z"), 300, List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(null, 15, null, null)))));

            // when & then
            assertThatCode(() -> service.createWorkoutHistory(UUID.randomUUID(), request))
                    .doesNotThrowAnyException();
        }
    }
}
