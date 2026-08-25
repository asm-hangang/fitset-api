package com.fitset.exercise.muscle.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleTest {

    @Nested
    class 사용자는_근육을_생성할_수_있다 {



        @Test
        void 유효한_값이면_생성된다() {
            Muscle muscle = Muscle.create("muscles/chest.webp", "가슴", "가슴 앞면을 덮는 대흉근.");

            assertThat(muscle.getThumbnailKey()).isEqualTo("muscles/chest.webp");
            assertThat(muscle.getName()).isEqualTo("가슴");
            assertThat(muscle.getDescription()).isEqualTo("가슴 앞면을 덮는 대흉근.");
        }
    }
}
