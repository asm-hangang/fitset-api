package com.fitset.exercise.component;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MuscleValidatorTest {

    @Mock
    MuscleRepository muscleRepository;

    @InjectMocks
    MuscleValidator muscleValidator;

    @Nested
    class 근육이_모두_있는지_확인한다 {

        @Test
        void 모두_있으면_통과한다() {
            // given
            given(muscleRepository.countByIdIn(any())).willReturn(2L);

            // when & then
            assertThatCode(() ->
                    muscleValidator.verifyAllExist(List.of(UUID.randomUUID(), UUID.randomUUID())))
                    .doesNotThrowAnyException();
        }

        @Test
        void 하나라도_없으면_MUSCLE_NOT_FOUND_예외() {
            // given
            given(muscleRepository.countByIdIn(any())).willReturn(1L);

            // when & then
            assertThatThrownBy(() ->
                    muscleValidator.verifyAllExist(List.of(UUID.randomUUID(), UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.MUSCLE_NOT_FOUND);
        }

        @Test
        void 같은_근육을_두_번_보내도_한_번으로_센다() {
            // given
            UUID chestId = UUID.randomUUID();
            given(muscleRepository.countByIdIn(any())).willReturn(1L);

            // when & then
            assertThatCode(() -> muscleValidator.verifyAllExist(List.of(chestId, chestId)))
                    .doesNotThrowAnyException();
        }
    }
}
