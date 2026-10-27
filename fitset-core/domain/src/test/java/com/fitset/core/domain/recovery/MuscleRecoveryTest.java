package com.fitset.core.domain.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleRecoveryTest {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");
    private static final RecoveryCapacity CAPACITY = new RecoveryCapacity(10);
    private static final HalfLife HALF_LIFE = new HalfLife(24);

    private MuscleFatigue 남은_자극(UUID muscleId, double effectiveSets) {
        return new MuscleFatigue(muscleId, HALF_LIFE, effectiveSets);
    }

    private MuscleRecovery 회복도(double effectiveSets) {
        return MuscleRecovery.ofAll(List.of(남은_자극(UUID.randomUUID(), effectiveSets)), CAPACITY, NOW).getFirst();
    }

    @Nested
    class 남은_자극을_감당_한계와_견줘_매긴다 {

        @Test
        void 자극이_없으면_100_이다() {
            assertThat(회복도(0).recoveryRate()).isEqualTo(100);
        }

        @Test
        void 한계의_절반이_남았으면_50_이다() {
            assertThat(회복도(5).recoveryRate()).isEqualTo(50);
        }

        @Test
        void 한계만큼_남았으면_0_이다() {
            assertThat(회복도(10).recoveryRate()).isZero();
        }

        @Test
        void 한계를_넘겨도_0_아래로는_가지_않는다() {
            assertThat(회복도(30).recoveryRate()).isZero();
        }
    }

    @Nested
    class 회복이_덜_된_부위가_먼저_온다 {

        @Test
        void 회복도_오름차순으로_정렬된다() {
            UUID 가슴 = UUID.randomUUID();
            UUID 삼두 = UUID.randomUUID();

            List<MuscleRecovery> recoveries = MuscleRecovery.ofAll(
                    List.of(남은_자극(가슴, 2), 남은_자극(삼두, 8)), CAPACITY, NOW);

            assertThat(recoveries).extracting(MuscleRecovery::muscleId).containsExactly(삼두, 가슴);
        }
    }

    @Nested
    class 다시_훈련할_수_있는_시각을_되짚는다 {

        @Test
        void 회복도가_90_에_닿는_시각을_돌려준다() {
            MuscleRecovery recovery = 회복도(4);

            assertThat(recovery.readyAt()).isEqualTo(NOW.plus(HALF_LIFE.duration().multipliedBy(2)));
        }

        @Test
        void 이미_90_이상이면_기다릴_것이_없다() {
            assertThat(회복도(1).readyAt()).isNull();
        }

        @Test
        void 자극이_없으면_기다릴_것이_없다() {
            assertThat(회복도(0).readyAt()).isNull();
        }
    }
}
