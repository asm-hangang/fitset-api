package com.fitset.exercise.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.fixture.exercise.EquipmentFixture;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EquipmentReaderTest {

    @Mock
    EquipmentRepository equipmentRepository;

    EquipmentReader equipmentReader;

    @BeforeEach
    void setUp() {
        equipmentReader = new EquipmentReader(
                equipmentRepository, new MediaUrlFactory(ExerciseFixture.CDN_BASE_URL));
    }

    @Nested
    class 장비를_식별자로_읽는다 {

        @Test
        void 존재하면_도메인으로_바꿔_반환한다() {
            // given
            given(equipmentRepository.findById(any()))
                    .willReturn(Optional.of(EquipmentFixture.barbellEntity()));

            // when & then
            Equipment equipment = equipmentReader.read(UUID.randomUUID());

            // then
            assertThat(equipment.name()).isEqualTo(EquipmentFixture.BARBELL_NAME);
            assertThat(equipment.thumbnailUrl()).isEqualTo(EquipmentFixture.BARBELL_THUMBNAIL_URL);
        }

        @Test
        void 존재하지_않으면_EQUIPMENT_NOT_FOUND_예외() {
            // given
            given(equipmentRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> equipmentReader.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    @Nested
    class 장비를_식별자_묶음으로_읽는다 {

        @Test
        void 빈_식별자_묶음이면_조회하지_않고_빈_목록을_반환한다() {
            assertThat(equipmentReader.readAllByIds(List.of())).isEmpty();
        }

        @Test
        void 찾은_장비를_도메인으로_바꿔_반환한다() {
            // given
            given(equipmentRepository.findAllByIdIn(any()))
                    .willReturn(List.of(EquipmentFixture.barbellEntity()));

            // when & then
            assertThat(equipmentReader.readAllByIds(Set.of(UUID.randomUUID())))
                    .extracting(Equipment::name)
                    .containsExactly(EquipmentFixture.BARBELL_NAME);
        }

        @Test
        void 식별자_묶음_중_하나라도_없으면_EQUIPMENT_NOT_FOUND_예외() {
            // given
            Set<UUID> equipmentIds = Set.of(UUID.randomUUID(), UUID.randomUUID());
            given(equipmentRepository.findAllByIdIn(any()))
                    .willReturn(List.of(EquipmentFixture.barbellEntity()));

            // when & then
            assertThatThrownBy(() -> equipmentReader.readAllByIds(equipmentIds))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }
}
