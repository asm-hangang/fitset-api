package com.fitset.core.domain.exercise.muscle;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class MuscleCategoryRepositoryTest extends RepositoryTestSupport {

    @Autowired
    MuscleCategoryRepository muscleCategoryRepository;

    @Autowired
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Nested
    class 고른_종목이_쓰는_근육만_준다 {

        @Test
        void 종목에_매핑되지_않은_근육은_빠진다() {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            muscleCategoryRepository.save(MuscleCategoryFixture.backEntity());

            assertThat(muscleCategoryRepository.findAllByExerciseIdIn(List.of(bench.getId())))
                    .extracting(MuscleCategory::getName)
                    .containsExactlyInAnyOrder("가슴", "삼두");
        }

        @Test
        void 종목_근육_매핑을_지우면_더는_오지_않는다() {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            exerciseMuscleRepository.deleteAllByExerciseId(bench.getId());

            assertThat(muscleCategoryRepository.findAllByExerciseIdIn(List.of(bench.getId()))).isEmpty();
        }
    }
}
