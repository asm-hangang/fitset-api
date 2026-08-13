package com.fitset.unit.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.Exercise;
import com.fitset.exercise.ExerciseReader;
import com.fitset.exercise.ExerciseRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseReaderTest {

    @Mock
    ExerciseRepository exerciseRepository;

    @InjectMocks
    ExerciseReader exerciseReader;

    @Nested
    class 종목을_식별자로_읽는다 {

        @Test
        void 존재하지_않으면_EXERCISE_NOT_FOUND_예외() {
            // given
            given(exerciseRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> exerciseReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 빈_식별자_묶음이면_조회하지_않고_빈_맵을_반환한다() {
            assertThat(exerciseReader.readAllByIds(List.of())).isEmpty();
        }

        @Test
        void 식별자_묶음을_식별자_기준_맵으로_반환한다() {
            // given
            UUID exerciseId = UUID.randomUUID();
            List<Exercise> exercises = ExerciseFixture.exercisesOf(List.of(exerciseId));
            given(exerciseRepository.findAllByIdIn(any())).willReturn(exercises);

            // when & then
            assertThat(exerciseReader.readAllByIds(Set.of(exerciseId))).containsOnlyKeys(exerciseId);
        }
    }

    @Nested
    class 요청에_담긴_종목이_모두_존재하는지_확인한다 {

        @Test
        void 하나라도_없으면_EXERCISE_NOT_FOUND_예외() {
            // given
            Set<UUID> ids = Set.of(UUID.randomUUID(), UUID.randomUUID());
            given(exerciseRepository.countByIdIn(any())).willReturn(1L);

            // when & then
            assertThatThrownBy(() -> exerciseReader.verifyAllExist(ids))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 모두_존재하면_통과한다() {
            // given
            Set<UUID> ids = Set.of(UUID.randomUUID(), UUID.randomUUID());
            given(exerciseRepository.countByIdIn(any())).willReturn(2L);

            // when & then
            assertThatCode(() -> exerciseReader.verifyAllExist(ids)).doesNotThrowAnyException();
        }
    }
}
