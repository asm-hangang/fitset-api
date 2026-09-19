package com.fitset.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class OneRepMaxTest {

    @Nested
    class 중량과_횟수를_한_번_들_수_있는_무게로_환산한다 {

        @Test
        void 여러_번_들었으면_Epley_공식으로_환산한다() {
            assertThat(OneRepMax.of(new BigDecimal("80.00"), 10)).isEqualByComparingTo("106.67");
        }

        @Test
        void 한_번_들었으면_그_중량_그대로다() {
            assertThat(OneRepMax.of(new BigDecimal("100.00"), 1)).isEqualByComparingTo("100.00");
        }

        @Test
        void 반복이_많으면_더_가벼운_중량이_더_높게_환산된다() {
            assertThat(OneRepMax.of(new BigDecimal("80.00"), 10))
                    .isGreaterThan(OneRepMax.of(new BigDecimal("100.00"), 1));
        }

        @Test
        void 들지_못한_세트는_0_이라_기록으로_잡히지_않는다() {
            assertThat(OneRepMax.of(BigDecimal.ZERO, 10)).isZero();
        }
    }
}
