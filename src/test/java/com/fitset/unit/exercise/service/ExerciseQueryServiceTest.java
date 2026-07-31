package com.fitset.unit.exercise.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.service.ExerciseQueryService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseQueryServiceTest {

    @Mock
    ExerciseRepository exerciseRepository;

    ExerciseQueryService service;

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        @Test
        void 존재하지_않는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            service = new ExerciseQueryService(exerciseRepository, new MediaUrlFactory("https://cdn.test"));
            given(exerciseRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getExercise(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
