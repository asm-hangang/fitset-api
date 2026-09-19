package com.fitset.exercise.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExerciseReaderTest {

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    ExerciseReader exerciseReader;

    @BeforeEach
    void setUp() {
        exerciseReader = new ExerciseReader(exerciseRepository, exerciseMuscleRepository,
                new MediaUrlFactory(ExerciseFixture.CDN_BASE_URL));
    }

    private ExerciseEntity 종목_행() {
        return ExerciseFixture.benchPressEntity(UUID.randomUUID());
    }

    @Nested
    class 종목을_식별자로_읽는다 {

        @Test
        void 존재하면_도메인으로_바꿔_반환한다() {
            // given
            ExerciseEntity entity = 종목_행();
            given(exerciseRepository.findById(any())).willReturn(Optional.of(entity));
            given(exerciseMuscleRepository.findByExerciseIdIn(anyCollection())).willReturn(List.of());

            // when
            Exercise exercise = exerciseReader.read(UUID.randomUUID());

            // then
            assertThat(exercise.name()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(exercise.thumbnailUrl()).isEqualTo(ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL);
            assertThat(exercise.muscles()).isEmpty();
        }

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
    }

    @Nested
    class 종목을_식별자_묶음으로_읽는다 {

        @Test
        void 빈_식별자_묶음이면_조회하지_않고_빈_목록을_반환한다() {
            assertThat(exerciseReader.readAllByIds(List.of())).isEmpty();
        }

        @Test
        void 찾은_종목을_도메인으로_바꿔_반환한다() {
            // given
            given(exerciseRepository.findAllByIdIn(any())).willReturn(List.of(종목_행()));
            given(exerciseMuscleRepository.findByExerciseIdIn(anyCollection())).willReturn(List.of());

            // when & then
            assertThat(exerciseReader.readAllByIds(Set.of(UUID.randomUUID())))
                    .extracting(Exercise::name)
                    .containsExactly(ExerciseFixture.BENCH_PRESS_NAME);
        }

        @Test
        void 식별자_묶음_중_하나라도_없으면_EXERCISE_NOT_FOUND_예외() {
            // given
            Set<UUID> exerciseIds = Set.of(UUID.randomUUID(), UUID.randomUUID());
            given(exerciseRepository.findAllByIdIn(any())).willReturn(List.of(종목_행()));

            // when & then
            assertThatThrownBy(() -> exerciseReader.readAllByIds(exerciseIds))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
