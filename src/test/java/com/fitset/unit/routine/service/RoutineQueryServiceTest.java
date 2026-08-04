package com.fitset.unit.routine.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.routine.service.RoutineQueryService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoutineQueryServiceTest {

    @Mock
    RoutineRepository routineRepository;

    @InjectMocks
    RoutineQueryService service;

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
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

            // when & then
            assertThatThrownBy(() -> service.getRoutine(UUID.randomUUID(), UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
