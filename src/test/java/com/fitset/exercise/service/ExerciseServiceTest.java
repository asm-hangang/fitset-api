package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceTest {

    @Mock
    ExerciseReader exerciseReader;

    @InjectMocks
    ExerciseService service;

    @Nested
    class 다른_도메인이_종목_실물을_붙인다 {

        @Test
        void 식별자_묶음으로_종목을_돌려준다() {
            // given
            UUID exerciseId = UUID.randomUUID();
            List<Exercise> exercises = ExerciseFixture.exercisesOf(List.of(exerciseId));
            given(exerciseReader.readAllByIds(any())).willReturn(exercises);

            // when & then
            assertThat(service.getExercises(Set.of(exerciseId))).isEqualTo(exercises);
        }

        @Test
        void 없는_종목이면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseReader.readAllByIds(any()))
                    .willThrow(new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

            // when & then
            assertThatThrownBy(() -> service.getExercises(Set.of(UUID.randomUUID())))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
