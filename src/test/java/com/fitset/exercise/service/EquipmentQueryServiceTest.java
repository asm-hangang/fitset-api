package com.fitset.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.dto.EquipmentListResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EquipmentQueryServiceTest {

    @Mock
    EquipmentRepository equipmentRepository;

    @InjectMocks
    EquipmentQueryService equipmentQueryService;

    @Nested
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 장비를_응답_DTO로_변환한다() {
            given(equipmentRepository.findAll())
                    .willReturn(List.of(Equipment.create("바벨", "https://cdn/barbell.webp")));

            EquipmentListResponse response = equipmentQueryService.getEquipments();

            assertThat(response.equipments()).hasSize(1);
            assertThat(response.equipments().get(0).name()).isEqualTo("바벨");
            assertThat(response.equipments().get(0).thumbnailUrl()).isEqualTo("https://cdn/barbell.webp");
        }
    }
}
