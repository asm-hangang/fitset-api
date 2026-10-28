package com.fitset.core.domain.exercise.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EquipmentCategoryTest {

    @Nested
    class 관리자는_장비_이름과_설명을_255자까지_고칠_수_있다 {

        @Test
        void 이백오십오자면_바뀐다() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            equipment.update("가".repeat(255), "나".repeat(255));

            assertThat(equipment.getName()).isEqualTo("가".repeat(255));
            assertThat(equipment.getDescription()).isEqualTo("나".repeat(255));
        }

        @Test
        void 이름이_이백오십오자를_넘으면_INVALID_REQUEST_예외() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            assertThatThrownBy(() -> equipment.update("가".repeat(256), "긴 봉에 원판을 끼워 쓰는 장비"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 설명이_이백오십오자를_넘으면_INVALID_REQUEST_예외() {
            EquipmentCategory equipment = EquipmentCategoryFixture.barbellEntity();

            assertThatThrownBy(() -> equipment.update("바벨", "나".repeat(256)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
