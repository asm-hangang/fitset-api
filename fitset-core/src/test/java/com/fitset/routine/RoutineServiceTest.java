package com.fitset.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.ExerciseReader;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.routine.RoutineFixture;
import com.fitset.routine.Routine;
import com.fitset.routine.RoutineCommitRequest;
import com.fitset.routine.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.RoutineDetailResponse;
import com.fitset.routine.RoutineReader;
import com.fitset.routine.RoutineService;
import com.fitset.routine.RoutineSummaryResponse;
import com.fitset.routine.RoutineWriter;
import java.math.BigDecimal;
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
class RoutineServiceTest {

    @Mock
    RoutineReader routineReader;

    @Mock
    RoutineWriter routineWriter;

    @Mock
    ExerciseReader exerciseReader;

    @InjectMocks
    RoutineService service;

    private RoutineCommitRequest requestWith(UUID exerciseId) {
        return new RoutineCommitRequest(
                "가슴·삼두 루틴 A",
                false,
                List.of(new InnerExerciseRequest(exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10,
                        null)))));
    }

    private void 종목_조회_스텁() {
        given(exerciseReader.readAllByIds(anyCollection()))
                .willAnswer(call -> ExerciseFixture.exerciseMapOf(call.getArgument(0)));
    }

    @Nested
    class 사용자는_본인_루틴_목록을_조회할_수_있다 {

        @Test
        void 최근_수정순으로_요약을_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(routineReader.readAllOwnedBy(ownerId))
                    .willReturn(List.of(RoutineFixture.routineNamed(ownerId, "가슴·삼두 루틴 A"),
                            RoutineFixture.routineNamed(ownerId, "등 루틴 B")));

            // when
            List<RoutineSummaryResponse> responses = service.getRoutines(ownerId);

            // then
            assertThat(responses).extracting(RoutineSummaryResponse::name)
                    .containsExactly("가슴·삼두 루틴 A", "등 루틴 B");
        }

        @Test
        void 루틴이_없으면_빈_목록을_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(routineReader.readAllOwnedBy(ownerId)).willReturn(List.of());

            // when & then
            assertThat(service.getRoutines(ownerId)).isEmpty();
        }
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 소유자가_요청하면_종목과_세트를_담아_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, new RoutineCommitRequest("가슴·삼두 루틴 A", false,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, null))))));
            given(routineReader.read(any())).willReturn(routine);
            종목_조회_스텁();

            // when
            RoutineDetailResponse response = service.getRoutine(ownerId, UUID.randomUUID());

            // then
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises()).hasSize(1);
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(routineReader.read(any())).willReturn(RoutineFixture.routineNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() -> service.getRoutine(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_루틴을_커밋할_수_있다 {

        @Test
        void 존재하지_않는_exerciseId면_EXERCISE_NOT_FOUND_예외() {
            // given
            willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseReader).verifyAllExist(anyCollection());

            // when & then
            assertThatThrownBy(() -> service.createRoutine(UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 유효한_요청이면_로그인_사용자를_소유자로_저장하고_상세를_반환한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            종목_조회_스텁();

            // when
            RoutineDetailResponse response = service.createRoutine(ownerId, requestWith(UUID.randomUUID()));

            // then
            ArgumentCaptor<Routine> captor = ArgumentCaptor.forClass(Routine.class);
            then(routineWriter).should().append(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(ownerId);
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises()).hasSize(1);
        }

        @Test
        void isAiGenerated가_null이면_false로_저장한다() {
            // given
            종목_조회_스텁();
            RoutineCommitRequest request = new RoutineCommitRequest("가슴·삼두 루틴 A", null,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(),
                            List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));

            // when
            RoutineDetailResponse response = service.createRoutine(UUID.randomUUID(), request);

            // then
            assertThat(response.isAiGenerated()).isFalse();
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(routineReader.read(any())).willReturn(RoutineFixture.routineNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() ->
                    service.replaceRoutine(UUID.randomUUID(), UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_스냅샷을_통째로_교체한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, new RoutineCommitRequest("예전 루틴", false,
                    List.of(new InnerExerciseRequest(UUID.randomUUID(), List.of(new InnerSetRequest(new BigDecimal("40.00"),
                            8, null), new InnerSetRequest(new BigDecimal("40.00"), 8, null))))));
            given(routineReader.read(any())).willReturn(routine);
            종목_조회_스텁();

            // when
            RoutineDetailResponse response =
                    service.replaceRoutine(ownerId, UUID.randomUUID(), requestWith(UUID.randomUUID()));

            // then
            assertThat(response.name()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(response.exercises().getFirst().sets()).hasSize(1);
            then(routineWriter).should().flush();
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            given(routineReader.read(any())).willReturn(RoutineFixture.routineNamed(UUID.randomUUID(), "가슴·삼두 루틴 A"));

            // when & then
            assertThatThrownBy(() -> service.deleteRoutine(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_루틴이_삭제된다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Routine routine = RoutineFixture.routineNamed(ownerId, "가슴·삼두 루틴 A");
            given(routineReader.read(any())).willReturn(routine);

            // when
            service.deleteRoutine(ownerId, UUID.randomUUID());

            // then
            then(routineWriter).should().remove(routine);
        }
    }
}
