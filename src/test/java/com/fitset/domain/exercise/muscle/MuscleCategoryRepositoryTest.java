package com.fitset.domain.exercise.muscle;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.RepositoryTestSupport;
import com.fitset.domain.exercise.Exercise;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("근육 리포지토리")
class MuscleCategoryRepositoryTest extends RepositoryTestSupport {

    @Nested
    @DisplayName("종목이 쓰는 근육을 조회할 때")
    class FindAllByExerciseIdIn {

        @Test
        @DisplayName("종목에 매핑되지 않은 근육은 빠진다")
        void excludesUnmappedMuscles() {
            Exercise bench = saveBenchPress();
            muscleCategoryRepository.save(MuscleCategoryFixture.backEntity());

            assertThat(muscleCategoryRepository.findAllByExerciseIdIn(List.of(bench.getId())))
                    .extracting(MuscleCategory::getName)
                    .containsExactlyInAnyOrder("가슴", "삼두");
        }

        @Test
        @DisplayName("종목 근육 매핑을 지우면 더는 오지 않는다")
        void excludesAfterMappingDeleted() {
            Exercise bench = saveBenchPress();

            exerciseMuscleRepository.deleteAllByExerciseId(bench.getId());

            assertThat(muscleCategoryRepository.findAllByExerciseIdIn(List.of(bench.getId()))).isEmpty();
        }
    }
}
