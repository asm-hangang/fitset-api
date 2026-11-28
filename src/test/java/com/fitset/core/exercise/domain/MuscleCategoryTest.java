package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("근육")
class MuscleCategoryTest {

    @Nested
    @DisplayName("이름과 설명을 고칠 때")
    class Update {

        @Test
        @DisplayName("255자면 바뀐다")
        void updatesAtTwoHundredFiftyFive() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            muscle.update("가".repeat(255), "나".repeat(255), 72);

            assertThat(muscle.getName()).isEqualTo("가".repeat(255));
            assertThat(muscle.getDescription()).isEqualTo("나".repeat(255));
            assertThat(muscle.getRecoveryHalfLifeHours()).isEqualTo(72);
        }

        @Test
        @DisplayName("이름이 255자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNameOverLimit() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가".repeat(256), "가슴 앞쪽 근육", 48))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("설명이 255자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenDescriptionOverLimit() {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가슴", "나".repeat(256), 48))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("회복 반감기를 정할 때")
    class RecoveryHalfLife {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        @DisplayName("0 이하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNotPositive(int recoveryHalfLifeHours) {
            MuscleCategory muscle = MuscleCategoryFixture.chestEntity();

            assertThatThrownBy(() -> muscle.update("가슴", "가슴 앞쪽 근육", recoveryHalfLifeHours))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
