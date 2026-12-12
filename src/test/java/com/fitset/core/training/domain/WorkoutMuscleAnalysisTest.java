package com.fitset.core.training.domain;

import static com.fitset.fixture.training.WorkoutFixture.dips;
import static com.fitset.fixture.training.WorkoutFixture.weightedExercise;
import static com.fitset.fixture.training.WorkoutFixture.workoutWith;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 근육 분석")
class WorkoutMuscleAnalysisTest {
    @Nested
    @DisplayName("주동근과 보조근을 분류할 때")
    class Muscles {

        @Test
        @DisplayName("종목 순서대로 주동 근육을 모으고 주동에 있는 근육은 보조에서 뺀다")
        void collectsPrimaryInOrderAndExcludesFromSecondary() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Workout workout = workoutWith(weightedExercise(benchId, "60", 10, 1), dips(dipsId));
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(List.of(
                    ExerciseFixture.withMuscles(benchId, List.of(chestId), List.of(tricepsId, shoulderId)),
                    ExerciseFixture.withMuscles(dipsId, List.of(tricepsId), List.of(chestId))));
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(chestId),
                    MuscleCategoryFixture.tricepsEntity(tricepsId),
                    MuscleCategoryFixture.shoulderEntity(shoulderId));

            // when & then
            WorkoutMuscleAnalysis analysis = new WorkoutMuscleAnalysis(workout, exerciseMuscles, muscles);
            assertThat(analysis.primaryMuscles())
                    .extracting(MuscleCategory::getId)
                    .containsExactly(chestId, tricepsId);
            assertThat(analysis.secondaryMuscles())
                    .extracting(MuscleCategory::getId)
                    .containsExactly(shoulderId);
        }
    }

    @Nested
    @DisplayName("근육별 활성화도를 계산할 때")
    class MuscleActivations {

        @Test
        @DisplayName("세트 수에 주동은 1, 보조는 0.5 를 곱해 근육별로 더한다")
        void weightsPrimaryOneSecondaryHalfPerMuscle() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID dipsId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            UUID shoulderId = UUID.randomUUID();
            Workout workout = workoutWith(weightedExercise(benchId, "60", 10, 3), dips(dipsId));
            ExerciseMuscles exerciseMuscles = ExerciseMuscles.from(List.of(
                    ExerciseFixture.withMuscles(benchId, List.of(chestId), List.of(tricepsId, shoulderId)),
                    ExerciseFixture.withMuscles(dipsId, List.of(tricepsId), List.of(chestId))));

            // when
            var muscles = List.of(
                    MuscleCategoryFixture.chestEntity(chestId),
                    MuscleCategoryFixture.tricepsEntity(tricepsId),
                    MuscleCategoryFixture.shoulderEntity(shoulderId));
            Map<UUID, Integer> activations = new WorkoutMuscleAnalysis(workout, exerciseMuscles, muscles).activations();

            // then
            assertThat(activations)
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            chestId, 100,
                            tricepsId, 71,
                            shoulderId, 43));
        }
    }
}
