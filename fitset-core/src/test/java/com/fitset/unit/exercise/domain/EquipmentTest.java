package com.fitset.unit.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Equipment;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EquipmentTest {

    @Nested
    class 사용자는_장비를_생성할_수_있다 {

        @Test
        void slug가_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Equipment.create(" ", "바벨"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 이름이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Equipment.create("barbell", " "))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Equipment equipment = Equipment.create("barbell", "바벨");

            assertThat(equipment.getSlug()).isEqualTo("barbell");
            assertThat(equipment.getName()).isEqualTo("바벨");
        }
    }
}
