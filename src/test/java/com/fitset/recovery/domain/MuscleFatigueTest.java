package com.fitset.recovery.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleFatigueTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");

    private final Muscle 가슴 = MuscleFixture.chest(UUID.randomUUID());
    private final Muscle 삼두 = MuscleFixture.triceps(UUID.randomUUID());

    private Exercise 종목(UUID exerciseId, MuscleRole 가슴_역할, MuscleRole 삼두_역할) {
        return ExerciseFixture.benchPress(exerciseId, UUID.randomUUID(), List.of(
                new ExerciseMuscle(UUID.randomUUID(), 가슴.id(), 가슴_역할),
                new ExerciseMuscle(UUID.randomUUID(), 삼두.id(), 삼두_역할)));
    }

    private ExerciseLoad 기록(UUID exerciseId, int setCount, Duration 지난_시간) {
        return new ExerciseLoad(exerciseId, NOW.minus(지난_시간), setCount);
    }

    private double 남은_자극(List<MuscleFatigue> fatigues, Muscle muscle) {
        return fatigues.stream()
                .filter(fatigue -> fatigue.muscleId().equals(muscle.id()))
                .findFirst()
                .orElseThrow()
                .effectiveSets();
    }

    @Nested
    class 세트_수를_부위_역할로_나눈다 {

        @Test
        void 주_자극은_세트_수를_그대로_받고_보조는_절반만_받는다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(기록(benchId, 4, Duration.ZERO)),
                    List.of(종목(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY)),
                    List.of(가슴, 삼두), NOW);

            assertThat(남은_자극(fatigues, 가슴)).isCloseTo(4, within(1e-9));
            assertThat(남은_자극(fatigues, 삼두)).isCloseTo(2, within(1e-9));
        }

        @Test
        void 여러_기록이_같은_부위를_치면_합쳐진다() {
            UUID benchId = UUID.randomUUID();
            UUID flyId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(기록(benchId, 4, Duration.ZERO), 기록(flyId, 3, Duration.ZERO)),
                    List.of(종목(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY),
                            종목(flyId, MuscleRole.PRIMARY, MuscleRole.SECONDARY)),
                    List.of(가슴, 삼두), NOW);

            assertThat(남은_자극(fatigues, 가슴)).isCloseTo(7, within(1e-9));
        }

        @Test
        void 자극이_없던_부위도_0_으로_나온다() {
            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(List.of(), List.of(), List.of(가슴, 삼두), NOW);

            assertThat(fatigues).extracting(MuscleFatigue::muscleId).containsExactly(가슴.id(), 삼두.id());
            assertThat(남은_자극(fatigues, 가슴)).isZero();
        }
    }

    @Nested
    class 시간이_지나면_부위마다_제_속도로_준다 {

        @Test
        void 반감기가_지나면_절반만_남는다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(기록(benchId, 4, Duration.ofHours(MuscleFixture.CHEST_HALF_LIFE_HOURS))),
                    List.of(종목(benchId, MuscleRole.PRIMARY, MuscleRole.SECONDARY)),
                    List.of(가슴, 삼두), NOW);

            assertThat(남은_자극(fatigues, 가슴)).isCloseTo(2, within(1e-9));
        }

        @Test
        void 반감기가_짧은_부위가_더_많이_준다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(
                    List.of(기록(benchId, 4, Duration.ofHours(24))),
                    List.of(종목(benchId, MuscleRole.PRIMARY, MuscleRole.PRIMARY)),
                    List.of(가슴, 삼두), NOW);

            assertThat(남은_자극(fatigues, 삼두)).isLessThan(남은_자극(fatigues, 가슴));
        }

        @Test
        void 부위별_반감기를_그대로_들고_나온다() {
            List<MuscleFatigue> fatigues = MuscleFatigue.foldAll(List.of(), List.of(), List.of(가슴, 삼두), NOW);

            assertThat(fatigues).extracting(MuscleFatigue::halfLife)
                    .containsExactly(new HalfLife(MuscleFixture.CHEST_HALF_LIFE_HOURS),
                            new HalfLife(MuscleFixture.TRICEPS_HALF_LIFE_HOURS));
        }
    }
}
