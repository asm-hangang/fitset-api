package com.fitset.workouttemplate.implement;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouttemplate.WorkoutTemplateRepository;
import java.util.UUID;

import com.fitset.workouttemplate.WorkoutTemplateValidator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkoutTemplateValidatorTest {

    @Mock
    WorkoutTemplateRepository workoutTemplateRepository;

    @InjectMocks
    WorkoutTemplateValidator workoutTemplateValidator;

    @Nested
    class 지정된_경우에만_루틴_존재를_확인한다 {

        @Test
        void 루틴을_지정하지_않았으면_조회하지_않는다() {
            // when
            workoutTemplateValidator.verifyExistsIfPresent(null);

            // then
            then(workoutTemplateRepository).should(never()).existsById(any());
        }

        @Test
        void 지정했는데_없으면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(workoutTemplateRepository.existsById(any())).willReturn(false);

            // when & then
            assertThatThrownBy(() -> workoutTemplateValidator.verifyExistsIfPresent(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 지정했고_있으면_통과한다() {
            // given
            given(workoutTemplateRepository.existsById(any())).willReturn(true);

            // when & then
            assertThatCode(() -> workoutTemplateValidator.verifyExistsIfPresent(UUID.randomUUID())).doesNotThrowAnyException();
        }
    }
}
