package com.fitset.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    @Nested
    class 사용자는_유사한_종목을_추천받을_수_있다 {

        @Test
        void 썸네일_키에서_디렉토리와_확장자를_뗀_동작_토큰을_얻는다() {
            // given
            Exercise exercise = new Exercise(UUID.randomUUID(), "아놀드 프레스",
                    "thumbnails/dumbbell-arnold-press.webp", "videos/dumbbell-arnold-press.mp4",
                    Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS, UUID.randomUUID(),
                    ExerciseFixture.instructions(), List.of());

            // when & then
            assertThat(exercise.movementToken()).isEqualTo("dumbbell-arnold-press");
        }
    }

    @Nested
    class 종목은_역할별로_근육을_가리킨다 {

        @Test
        void 역할로_추린_근육만_돌려준다() {
            // given
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            Exercise exercise = ExerciseFixture.benchPress(UUID.randomUUID(), UUID.randomUUID(), List.of(
                    new ExerciseMuscle(UUID.randomUUID(), chestId, MuscleRole.PRIMARY),
                    new ExerciseMuscle(UUID.randomUUID(), tricepsId, MuscleRole.SECONDARY)));

            // when & then
            assertThat(exercise.muscleIdsOf(MuscleRole.PRIMARY)).containsExactly(chestId);
            assertThat(exercise.muscleIdsOf(MuscleRole.SECONDARY)).containsExactly(tricepsId);
            assertThat(exercise.muscleIds()).containsExactly(chestId, tricepsId);
        }
    }
}
