package com.fitset.recovery.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FatigueDecayTest {

    private static final int HALF_LIFE_HOURS = 24;

    @Nested
    class 피로는_반감기를_두고_줄어든다 {

        @Test
        void 끝난_직후에는_그대로_남아_있다() {
            double remaining = FatigueDecay.remainingAfter(Duration.ZERO, HALF_LIFE_HOURS);

            assertThat(remaining).isEqualTo(1);
        }

        @Test
        void 반감기가_지나면_절반이_남는다() {
            double remaining = FatigueDecay.remainingAfter(Duration.ofHours(24), HALF_LIFE_HOURS);

            assertThat(remaining).isCloseTo(0.5, within(1e-9));
        }

        @Test
        void 반감기_세_번이_지나면_팔분의_일이_남는다() {
            double remaining = FatigueDecay.remainingAfter(Duration.ofHours(72), HALF_LIFE_HOURS);

            assertThat(remaining).isCloseTo(0.125, within(1e-9));
        }

        @Test
        void 반감기가_길수록_천천히_준다() {
            double fast = FatigueDecay.remainingAfter(Duration.ofHours(24), 24);
            double slow = FatigueDecay.remainingAfter(Duration.ofHours(24), 48);

            assertThat(slow).isGreaterThan(fast);
        }
    }

    @Nested
    class 목표치까지_걸리는_시간을_되짚는다 {

        @Test
        void 절반이_되려면_반감기만큼_걸린다() {
            Duration taken = FatigueDecay.timeToFall(8, 4, HALF_LIFE_HOURS);

            assertThat(taken).isEqualTo(Duration.ofHours(24));
        }

        @Test
        void 사분의_일이_되려면_반감기_두_번이_걸린다() {
            Duration taken = FatigueDecay.timeToFall(8, 2, HALF_LIFE_HOURS);

            assertThat(taken).isEqualTo(Duration.ofHours(48));
        }

        @Test
        void 이미_목표치면_기다릴_시간이_없다() {
            Duration taken = FatigueDecay.timeToFall(4, 4, HALF_LIFE_HOURS);

            assertThat(taken).isZero();
        }
    }
}
