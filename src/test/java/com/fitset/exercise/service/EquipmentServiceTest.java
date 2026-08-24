package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.implement.EquipmentReader;
import com.fitset.exercise.implement.MediaUrlFactory;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EquipmentServiceTest {

    @Mock
    EquipmentReader equipmentReader;

    EquipmentService service;

    @Nested
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 등록된_장비를_썸네일_URL과_함께_응답으로_변환한다() {
            // given
            service = new EquipmentService(equipmentReader, new MediaUrlFactory("https://cdn.test"));
            given(equipmentReader.readAll())
                    .willReturn(List.of(Equipment.create("equipments/barbell.webp", "바벨", "긴 봉 양 끝에 원판을 끼워 쓰는 기구."),
                            Equipment.create("equipments/dumbbell.webp", "덤벨", "한 손으로 드는 짧은 기구.")));

            // when
            List<EquipmentResponse> items = service.getEquipments();

            // then
            assertThat(items)
                    .extracting(EquipmentResponse::name, EquipmentResponse::thumbnailUrl)
                    .containsExactly(
                            tuple("바벨", "https://cdn.test/equipments/barbell.webp"),
                            tuple("덤벨", "https://cdn.test/equipments/dumbbell.webp"));
        }

        @Test
        void 등록된_장비가_없으면_빈_목록을_반환한다() {
            // given
            service = new EquipmentService(equipmentReader, new MediaUrlFactory("https://cdn.test"));
            given(equipmentReader.readAll()).willReturn(List.of());

            // when
            List<EquipmentResponse> items = service.getEquipments();

            // then
            assertThat(items).isEmpty();
        }
    }
}
