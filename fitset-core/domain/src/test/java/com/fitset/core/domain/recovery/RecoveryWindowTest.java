package com.fitset.core.domain.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RecoveryWindowTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");

    @Nested
    class 구간은_가장_느린_부위에_맞춘다 {

        @Test
        void 가장_긴_반감기의_여덟_배만큼_거슬러_올라간다() {
            List<MuscleCategory> muscles = List.of(
                    MuscleCategoryFixture.chestEntity(), MuscleCategoryFixture.tricepsEntity());

            RecoveryWindow window = RecoveryWindow.of(muscles, NOW);

            assertThat(window.from())
                    .isEqualTo(NOW.minus(Duration.ofHours(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS * 8)));
            assertThat(window.to()).isEqualTo(NOW);
        }

        @Test
        void 부위가_없으면_거슬러_올라가지_않는다() {
            RecoveryWindow window = RecoveryWindow.of(List.of(), NOW);

            assertThat(window.from()).isEqualTo(NOW);
        }
    }
}
