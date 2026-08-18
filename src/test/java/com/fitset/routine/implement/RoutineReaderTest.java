package com.fitset.routine.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.routine.RoutineFixture;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoutineReaderTest {

    @Mock
    RoutineRepository routineRepository;

    @InjectMocks
    RoutineReader routineReader;

    @Nested
    class 루틴을_식별자로_읽는다 {

        @Test
        void 존재하면_반환한다() {
            // given
            Routine routine = RoutineFixture.routineNamed(UUID.randomUUID(), "가슴·삼두 루틴 A");
            given(routineRepository.findById(any())).willReturn(Optional.of(routine));

            // when & then
            assertThat(routineReader.read(UUID.randomUUID())).isSameAs(routine);
        }

        @Test
        void 존재하지_않으면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(routineRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> routineReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
