package com.fitset.domain.training.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.user.profile.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("회복 감당 한계")
class RecoveryCapacityTest {

    @Nested
    @DisplayName("숙련도로 정할 때")
    class Of {

        @Test
        @DisplayName("숙련도가 높을수록 더 받아 낸다")
        void higherLevelTakesMore() {
            assertThat(RecoveryCapacity.of(Level.BEGINNER).effectiveSets())
                    .isLessThan(RecoveryCapacity.of(Level.INTERMEDIATE).effectiveSets())
                    .isLessThan(RecoveryCapacity.of(Level.ADVANCED).effectiveSets());
        }
    }

    @Nested
    @DisplayName("쓴 비율을 구할 때")
    class UsedRatioBy {

        @Test
        @DisplayName("한계의 절반을 쓰면 절반이다")
        void halfWhenHalfUsed() {
            assertThat(new RecoveryCapacity(10).usedRatioBy(5)).isEqualTo(0.5);
        }

        @Test
        @DisplayName("한계를 넘겨 쳐도 1 에서 멈춘다")
        void capsAtOneOverCapacity() {
            assertThat(new RecoveryCapacity(10).usedRatioBy(30)).isEqualTo(1);
        }
    }
}
