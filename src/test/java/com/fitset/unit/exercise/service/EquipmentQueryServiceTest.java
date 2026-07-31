package com.fitset.unit.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.service.EquipmentQueryService;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EquipmentQueryServiceTest {

    @Mock
    EquipmentRepository equipmentRepository;

    EquipmentQueryService service;

    @Nested
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 등록된_장비를_썸네일_URL과_함께_응답으로_변환한다() {
            // given
            service = new EquipmentQueryService(equipmentRepository, new MediaUrlFactory("https://cdn.test"));
            given(equipmentRepository.findAll())
                    .willReturn(List.of(Equipment.create("barbell", "바벨"), Equipment.create("dumbbell", "덤벨")));

            // when
            List<EquipmentResponse> items = service.getEquipments().items();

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
            service = new EquipmentQueryService(equipmentRepository, new MediaUrlFactory("https://cdn.test"));
            given(equipmentRepository.findAll()).willReturn(List.of());

            // when
            List<EquipmentResponse> items = service.getEquipments().items();

            // then
            assertThat(items).isEmpty();
        }
    }
}
