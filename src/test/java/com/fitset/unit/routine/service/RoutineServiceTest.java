package com.fitset.unit.routine.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.routine.service.RoutineService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoutineServiceTest {

    @Mock
    RoutineRepository routineRepository;

    @Mock
    ExerciseQueryService exerciseQueryService;

    @InjectMocks
    RoutineService service;

    private RoutineCommitRequest requestWith(UUID exerciseId) {
        return new RoutineCommitRequest(
                "가슴·삼두 루틴 A",
                false,
                List.of(new InnerExerciseRequest(exerciseId, List.of(new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(routineRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getRoutine(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            Routine routine = Routine.create(UUID.randomUUID(), "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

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
            given(exerciseQueryService.getExerciseEntity(any()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.createRoutine(UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(routineRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() ->
                    service.replaceRoutine(UUID.randomUUID(), UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            Routine routine = Routine.create(UUID.randomUUID(), "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

            // when & then
            assertThatThrownBy(() ->
                    service.replaceRoutine(UUID.randomUUID(), UUID.randomUUID(), requestWith(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(routineRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.deleteRoutine(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 타인의_루틴이면_ROUTINE_FORBIDDEN_예외() {
            // given
            Routine routine = Routine.create(UUID.randomUUID(), "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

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
            Routine routine = Routine.create(ownerId, "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

            // when
            service.deleteRoutine(ownerId, UUID.randomUUID());

            // then
            then(routineRepository).should().delete(routine);
        }
    }
}
