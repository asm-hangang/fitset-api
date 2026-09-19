package com.fitset.stats.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleVolumeTest {

    private static final UUID CHEST_ID = UUID.randomUUID();
    private static final UUID TRICEPS_ID = UUID.randomUUID();

    private Exercise 종목(UUID exerciseId, ExerciseMuscle... muscles) {
        return ExerciseFixture.benchPress(exerciseId, UUID.randomUUID(), List.of(muscles));
    }

    private ExerciseMuscle 근육(UUID muscleId, MuscleRole role) {
        return new ExerciseMuscle(UUID.randomUUID(), muscleId, role);
    }

    private ExerciseVolume 집계(UUID exerciseId, int setCount, int reps, String volume) {
        return new ExerciseVolume(exerciseId, setCount, reps, new BigDecimal(volume));
    }

    @Nested
    class 종목별_집계를_부위로_접는다 {

        @Test
        void 주_자극은_세트_수와_볼륨을_그대로_받는다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(benchId, 4, 40, "2400.00")),
                    List.of(종목(benchId, 근육(CHEST_ID, MuscleRole.PRIMARY))));

            assertThat(folded).singleElement()
                    .satisfies(volume -> {
                        assertThat(volume.muscleId()).isEqualTo(CHEST_ID);
                        assertThat(volume.setCount()).isEqualByComparingTo("4");
                        assertThat(volume.volume()).isEqualByComparingTo("2400.00");
                    });
        }

        @Test
        void 보조_자극은_절반만_받는다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(benchId, 4, 40, "2400.00")),
                    List.of(종목(benchId,
                            근육(CHEST_ID, MuscleRole.PRIMARY),
                            근육(TRICEPS_ID, MuscleRole.SECONDARY))));

            assertThat(folded).extracting(MuscleVolume::muscleId).containsExactly(CHEST_ID, TRICEPS_ID);
            assertThat(folded.get(1).setCount()).isEqualByComparingTo("2.0");
            assertThat(folded.get(1).volume()).isEqualByComparingTo("1200.00");
        }

        @Test
        void 여러_종목이_같은_부위를_치면_합쳐진다() {
            UUID benchId = UUID.randomUUID();
            UUID flyId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(benchId, 4, 40, "2400.00"), 집계(flyId, 3, 36, "540.00")),
                    List.of(종목(benchId, 근육(CHEST_ID, MuscleRole.PRIMARY)),
                            종목(flyId, 근육(CHEST_ID, MuscleRole.PRIMARY))));

            assertThat(folded).singleElement()
                    .satisfies(volume -> {
                        assertThat(volume.setCount()).isEqualByComparingTo("7");
                        assertThat(volume.volume()).isEqualByComparingTo("2940.00");
                    });
        }

        @Test
        void 중량이_없는_종목도_세트_수는_센다() {
            UUID plankId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(plankId, 3, 0, "0")),
                    List.of(종목(plankId, 근육(CHEST_ID, MuscleRole.PRIMARY))));

            assertThat(folded).singleElement()
                    .satisfies(volume -> {
                        assertThat(volume.setCount()).isEqualByComparingTo("3");
                        assertThat(volume.volume()).isEqualByComparingTo("0");
                    });
        }

        @Test
        void 부위가_붙지_않은_종목은_분포에_나오지_않는다() {
            UUID benchId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(benchId, 4, 40, "2400.00")),
                    List.of(종목(benchId)));

            assertThat(folded).isEmpty();
        }
    }

    @Nested
    class 많이_자극한_부위가_먼저_온다 {

        @Test
        void 가중_세트_수_내림차순으로_정렬된다() {
            UUID benchId = UUID.randomUUID();
            UUID pushDownId = UUID.randomUUID();

            List<MuscleVolume> folded = MuscleVolume.foldAll(
                    List.of(집계(benchId, 2, 20, "1200.00"), 집계(pushDownId, 5, 50, "750.00")),
                    List.of(종목(benchId, 근육(CHEST_ID, MuscleRole.PRIMARY)),
                            종목(pushDownId, 근육(TRICEPS_ID, MuscleRole.PRIMARY))));

            assertThat(folded).extracting(MuscleVolume::muscleId).containsExactly(TRICEPS_ID, CHEST_ID);
        }
    }
}
