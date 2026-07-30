package com.fitset.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleTest {

    @Nested
    class 근육을_생성한다 {

        @Test
        void 이름이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Muscle.create(" ", "https://cdn/x.webp"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 썸네일이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Muscle.create("가슴", " "))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Muscle muscle = Muscle.create("가슴", "https://cdn/chest.webp");

            assertThat(muscle.getName()).isEqualTo("가슴");
            assertThat(muscle.getThumbnailUrl()).isEqualTo("https://cdn/chest.webp");
        }
    }
}
