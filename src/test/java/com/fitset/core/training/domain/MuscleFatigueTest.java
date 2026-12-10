package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("근육 피로")
class MuscleFatigueTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");

    private final MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
    private final MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());

    private ExerciseMuscles exerciseMuscles(UUID exerciseId, MuscleRole chestRole, MuscleRole tricepsRole) {
        return new ExerciseMuscles(List.of(
                new ExerciseMuscle(exerciseId, chest.getId(), chestRole),
                new ExerciseMuscle(exerciseId, triceps.getId(), tricepsRole)));
    }

    private ExerciseLoad load(UUID exerciseId, int setCount, Duration elapsed) {
        return new ExerciseLoad(exerciseId, NOW.minus(elapsed), setCount);
    }

    private double remainingOf(List<MuscleFatigue> fatigues, MuscleCategory muscle) {
        return fatigues.stream()
                .filter(fatigue -> fatigue.muscleId().equals(muscle.getId()))
                .findFirst()
                .orElseThrow()
                .effectiveSets();
    }

    @Nested
    @DisplayName("세트 수를 부위별로 나눌 때")
    class FoldSets {

        @Test
        @DisplayName("주 자극은 세트 수를 그대로 받고 보조는 절반만 받는다")
        void primaryFullSecondaryHalf() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(load(benchId, 4, Duration.ZERO)),
                    exerciseMuscles(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY),
                    List.of(chest, triceps),
                    NOW);

            assertThat(remainingOf(fatigues, chest)).isCloseTo(4, within(1e-9));
            assertThat(remainingOf(fatigues, triceps)).isCloseTo(2, within(1e-9));
        }

        @Test
        @DisplayName("여러 기록이 같은 부위를 치면 합쳐진다")
        void sumsLoadsOnSameMuscle() {
            UUID benchId = UUID.randomUUID();
            UUID flyId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(load(benchId, 4, Duration.ZERO), load(flyId, 3, Duration.ZERO)),
                    new ExerciseMuscles(Stream.concat(
                                    exerciseMuscles(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY)
                                            .values()
                                            .stream(),
                                    exerciseMuscles(flyId, MuscleRole.PRIMARY, MuscleRole.SECONDARY).values().stream())
                            .toList()),
                    List.of(chest, triceps),
                    NOW);

            assertThat(remainingOf(fatigues, chest)).isCloseTo(7, within(1e-9));
        }

        @Test
        @DisplayName("자극이 없던 부위도 0 으로 나온다")
        void zeroForUnloadedMuscle() {
            List<MuscleFatigue> fatigues =
                    MuscleFatigue.foldAll(List.of(), new ExerciseMuscles(List.of()), List.of(chest, triceps), NOW);

            assertThat(fatigues).extracting(MuscleFatigue::muscleId).containsExactly(chest.getId(), triceps.getId());
            assertThat(remainingOf(fatigues, chest)).isZero();
        }
    }

    @Nested
    @DisplayName("시간이 지났을 때")
    class DecayOverTime {

        @Test
        @DisplayName("반감기가 지나면 절반만 남는다")
        void halfAfterOneHalfLife() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(load(benchId, 4, Duration.ofHours(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS))),
                    exerciseMuscles(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY),
                    List.of(chest, triceps),
                    NOW);

            assertThat(remainingOf(fatigues, chest)).isCloseTo(2, within(1e-9));
        }

        @Test
        @DisplayName("반감기가 짧은 부위가 더 많이 준다")
        void shorterHalfLifeDecaysMore() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(load(benchId, 4, Duration.ofHours(24))),
                    exerciseMuscles(benchId, MuscleRole.PRIMARY, MuscleRole.PRIMARY),
                    List.of(chest, triceps),
                    NOW);

            assertThat(remainingOf(fatigues, triceps)).isLessThan(remainingOf(fatigues, chest));
        }

        @Test
        @DisplayName("부위별 반감기를 그대로 들고 나온다")
        void carriesHalfLifePerMuscle() {
            List<MuscleFatigue> fatigues =
                    MuscleFatigue.foldAll(List.of(), new ExerciseMuscles(List.of()), List.of(chest, triceps), NOW);

            assertThat(fatigues)
                    .extracting(MuscleFatigue::halfLife)
                    .containsExactly(
                            new HalfLife(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS),
                            new HalfLife(MuscleCategoryFixture.TRICEPS_HALF_LIFE_HOURS));
        }
    }
}
