package com.fitset.domain.training.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("회복 구간")
class RecoveryWindowTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");

    @Nested
    @DisplayName("구간을 정할 때")
    class Of {

        @Test
        @DisplayName("가장 긴 반감기의 여덟 배만큼 거슬러 올라간다")
        void goesBackEightTimesLongestHalfLife() {
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(), MuscleCategoryFixture.tricepsEntity());

            RecoveryWindow window = RecoveryWindow.of(muscles, NOW);

            assertThat(window.from())
                    .isEqualTo(NOW.minus(Duration.ofHours(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS * 8)));
            assertThat(window.to()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("부위가 없으면 거슬러 올라가지 않는다")
        void noLookbackWhenNoMuscle() {
            RecoveryWindow window = RecoveryWindow.of(List.of(), NOW);

            assertThat(window.from()).isEqualTo(NOW);
        }
    }
}
