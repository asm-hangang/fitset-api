package com.fitset.domain.training.recovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("반감기")
class HalfLifeTest {

    private final HalfLife oneDay = new HalfLife(24);

    @Nested
    @DisplayName("남은 비율을 구할 때")
    class RemainingAfter {

        @Test
        @DisplayName("끝난 직후에는 그대로 남아 있다")
        void fullRightAfter() {
            assertThat(oneDay.remainingAfter(Duration.ZERO)).isEqualTo(1);
        }

        @Test
        @DisplayName("반감기가 지나면 절반이 남는다")
        void halfAfterOneHalfLife() {
            assertThat(oneDay.remainingAfter(Duration.ofHours(24))).isCloseTo(0.5, within(1e-9));
        }

        @Test
        @DisplayName("반감기 세 번이 지나면 팔분의 일이 남는다")
        void eighthAfterThreeHalfLives() {
            assertThat(oneDay.remainingAfter(Duration.ofHours(72))).isCloseTo(0.125, within(1e-9));
        }

        @Test
        @DisplayName("반감기가 길수록 천천히 준다")
        void decaysSlowerWithLongerHalfLife() {
            double twoDays = new HalfLife(48).remainingAfter(Duration.ofHours(24));

            assertThat(twoDays).isGreaterThan(oneDay.remainingAfter(Duration.ofHours(24)));
        }
    }

    @Nested
    @DisplayName("목표치까지 걸리는 시간을 구할 때")
    class TimeToFall {

        @Test
        @DisplayName("절반이 되려면 반감기만큼 걸린다")
        void oneHalfLifeToHalve() {
            assertThat(oneDay.timeToFall(8, 4)).isEqualTo(Duration.ofHours(24));
        }

        @Test
        @DisplayName("사분의 일이 되려면 반감기 두 번이 걸린다")
        void twoHalfLivesToQuarter() {
            assertThat(oneDay.timeToFall(8, 2)).isEqualTo(Duration.ofHours(48));
        }

        @Test
        @DisplayName("이미 목표치면 기다릴 시간이 없다")
        void zeroWhenAlreadyAtTarget() {
            assertThat(oneDay.timeToFall(4, 4)).isZero();
        }
    }
}
