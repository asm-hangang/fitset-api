package com.fitset.core.domain.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.user.profile.Level;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RecoveryCapacityTest {

    @Nested
    class 감당_한계는_숙련도를_따른다 {

        @Test
        void 숙련도가_높을수록_더_받아_낸다() {
            assertThat(RecoveryCapacity.of(Level.BEGINNER).effectiveSets())
                    .isLessThan(RecoveryCapacity.of(Level.INTERMEDIATE).effectiveSets())
                    .isLessThan(RecoveryCapacity.of(Level.ADVANCED).effectiveSets());
        }
    }

    @Nested
    class 쓴_비율은_1_을_넘지_않는다 {

        @Test
        void 한계의_절반을_쓰면_절반이다() {
            assertThat(new RecoveryCapacity(10).usedRatioBy(5)).isEqualTo(0.5);
        }

        @Test
        void 한계를_넘겨_쳐도_1_에서_멈춘다() {
            assertThat(new RecoveryCapacity(10).usedRatioBy(30)).isEqualTo(1);
        }
    }
}
