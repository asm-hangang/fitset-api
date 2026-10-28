package com.fitset.core.domain.exercise.muscle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MuscleCategoryTest {

    @Nested
    class 관리자는_근육_이름과_설명을_255자까지_고칠_수_있다 {

        @Test
        void 이백오십오자면_바뀐다() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            muscle.update("가".repeat(255), "나".repeat(255), 72);

            assertThat(muscle.getName()).isEqualTo("가".repeat(255));
            assertThat(muscle.getDescription()).isEqualTo("나".repeat(255));
            assertThat(muscle.getRecoveryHalfLifeHours()).isEqualTo(72);
        }

        @Test
        void 이름이_이백오십오자를_넘으면_INVALID_REQUEST_예외() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가".repeat(256), "가슴 앞쪽 근육", 48))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 설명이_이백오십오자를_넘으면_INVALID_REQUEST_예외() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가슴", "나".repeat(256), 48))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 회복_반감기는_양수다 {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void 영_이하면_INVALID_REQUEST_예외(int recoveryHalfLifeHours) {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가슴", "가슴 앞쪽 근육", recoveryHalfLifeHours))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
