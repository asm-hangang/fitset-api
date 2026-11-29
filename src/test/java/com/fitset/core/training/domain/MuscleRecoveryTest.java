package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("근육 회복도")
class MuscleRecoveryTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");
    private static final RecoveryCapacity CAPACITY = new RecoveryCapacity(10);
    private static final HalfLife HALF_LIFE = new HalfLife(24);

    private MuscleFatigue fatigueOf(UUID muscleId, double effectiveSets) {
        return new MuscleFatigue(muscleId, HALF_LIFE, effectiveSets);
    }

    private MuscleRecovery recoveryOf(double effectiveSets) {
        return MuscleRecovery.ofAll(List.of(fatigueOf(UUID.randomUUID(), effectiveSets)), CAPACITY, NOW)
                .getFirst();
    }

    @Nested
    @DisplayName("회복도를 매길 때")
    class RecoveryRate {

        @Test
        @DisplayName("자극이 없으면 100 이다")
        void hundredWhenNoFatigue() {
            assertThat(recoveryOf(0).recoveryRate()).isEqualTo(100);
        }

        @Test
        @DisplayName("한계의 절반이 남았으면 50 이다")
        void fiftyAtHalfCapacity() {
            assertThat(recoveryOf(5).recoveryRate()).isEqualTo(50);
        }

        @Test
        @DisplayName("한계만큼 남았으면 0 이다")
        void zeroAtCapacity() {
            assertThat(recoveryOf(10).recoveryRate()).isZero();
        }

        @Test
        @DisplayName("한계를 넘겨도 0 아래로는 가지 않는다")
        void notBelowZeroOverCapacity() {
            assertThat(recoveryOf(30).recoveryRate()).isZero();
        }
    }

    @Nested
    @DisplayName("여러 부위를 매길 때")
    class OfAll {

        @Test
        @DisplayName("회복도 오름차순으로 정렬된다")
        void sortsByRecoveryRateAsc() {
            UUID chest = UUID.randomUUID();
            UUID triceps = UUID.randomUUID();

            List<MuscleRecovery> recoveries =
                    MuscleRecovery.ofAll(List.of(fatigueOf(chest, 2), fatigueOf(triceps, 8)), CAPACITY, NOW);

            assertThat(recoveries).extracting(MuscleRecovery::muscleId).containsExactly(triceps, chest);
        }
    }

    @Nested
    @DisplayName("다시 훈련할 수 있는 시각을 구할 때")
    class ReadyAt {

        @Test
        @DisplayName("회복도가 90 에 닿는 시각을 돌려준다")
        void returnsWhenRateReachesNinety() {
            MuscleRecovery recovery = recoveryOf(4);

            assertThat(recovery.readyAt())
                    .isEqualTo(NOW.plus(HALF_LIFE.duration().multipliedBy(2)));
        }

        @Test
        @DisplayName("이미 90 이상이면 기다릴 것이 없다")
        void nullWhenAlreadyNinety() {
            assertThat(recoveryOf(1).readyAt()).isNull();
        }

        @Test
        @DisplayName("자극이 없으면 기다릴 것이 없다")
        void nullWhenNoFatigue() {
            assertThat(recoveryOf(0).readyAt()).isNull();
        }
    }
}
