package com.fitset.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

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
