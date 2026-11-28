package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("장비")
class EquipmentCategoryTest {

    @Nested
    @DisplayName("이름과 설명을 고칠 때")
    class Update {

        @Test
        @DisplayName("255자면 바뀐다")
        void updatesAtTwoHundredFiftyFive() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            equipment.update("가".repeat(255), "나".repeat(255));

            assertThat(equipment.getName()).isEqualTo("가".repeat(255));
            assertThat(equipment.getDescription()).isEqualTo("나".repeat(255));
        }

        @Test
        @DisplayName("이름이 255자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNameOverLimit() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            assertThatThrownBy(() -> equipment.update("가".repeat(256), "긴 봉에 원판을 끼워 쓰는 장비"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("설명이 255자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenDescriptionOverLimit() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            assertThatThrownBy(() -> equipment.update("바벨", "나".repeat(256)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
