package com.fitset.unit.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleTest {

    @Nested
    class 사용자는_근육을_생성할_수_있다 {

        @Test
        void slug가_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Muscle.create(" ", "가슴"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 이름이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Muscle.create("chest", " "))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Muscle muscle = Muscle.create("chest", "가슴");

            assertThat(muscle.getSlug()).isEqualTo("chest");
            assertThat(muscle.getName()).isEqualTo("가슴");
        }
    }
}
