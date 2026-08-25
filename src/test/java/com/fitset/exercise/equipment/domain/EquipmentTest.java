package com.fitset.exercise.equipment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EquipmentTest {

    @Nested
    class 사용자는_장비를_생성할_수_있다 {



        @Test
        void 유효한_값이면_생성된다() {
            Equipment equipment = Equipment.create("equipments/barbell.webp", "바벨", "긴 봉 양 끝에 원판을 끼워 쓰는 기구.");

            assertThat(equipment.getThumbnailKey()).isEqualTo("equipments/barbell.webp");
            assertThat(equipment.getName()).isEqualTo("바벨");
            assertThat(equipment.getDescription()).isEqualTo("긴 봉 양 끝에 원판을 끼워 쓰는 기구.");
        }
    }
}
