package com.fitset.exercise.implement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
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

        @Test
        void 식별자_묶음_중_하나라도_없으면_EXERCISE_NOT_FOUND_예외() {
            // given
            UUID foundId = UUID.randomUUID();
            Set<UUID> exerciseIds = Set.of(foundId, UUID.randomUUID());
            List<Exercise> found = ExerciseFixture.exercisesOf(List.of(foundId));
            given(exerciseRepository.findAllByIdIn(any())).willReturn(found);

            // when & then
            assertThatThrownBy(() -> exerciseReader.readAllByIds(exerciseIds))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
