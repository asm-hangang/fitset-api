package com.fitset.exercise.equipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.equipment.domain.Equipment;
import com.fitset.fixture.exercise.EquipmentFixture;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EquipmentReaderTest {

    @Mock
    EquipmentRepository equipmentRepository;

    @InjectMocks
    EquipmentReader equipmentReader;

    @Nested
    class 장비를_식별자로_읽는다 {

        @Test
        void 존재하면_해당_장비를_반환한다() {
            // given
            UUID equipmentId = UUID.randomUUID();
            Equipment barbell = EquipmentFixture.barbellWithId(equipmentId);
            given(equipmentRepository.findById(any())).willReturn(Optional.of(barbell));

            // when & then
            assertThat(equipmentReader.read(equipmentId)).isSameAs(barbell);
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

        @Test
        void 빈_식별자_묶음이면_조회하지_않고_빈_맵을_반환한다() {
            assertThat(equipmentReader.readAllByIds(List.of())).isEmpty();
        }

        @Test
        void 식별자_묶음을_식별자_기준_맵으로_반환한다() {
            // given
            UUID equipmentId = UUID.randomUUID();
            List<Equipment> barbell = List.of(EquipmentFixture.barbellWithId(equipmentId));
            given(equipmentRepository.findAllByIdIn(any())).willReturn(barbell);

            // when & then
            assertThat(equipmentReader.readAllByIds(Set.of(equipmentId))).containsOnlyKeys(equipmentId);
        }

        @Test
        void 식별자_묶음_중_하나라도_없으면_EQUIPMENT_NOT_FOUND_예외() {
            // given
            UUID foundId = UUID.randomUUID();
            Set<UUID> equipmentIds = Set.of(foundId, UUID.randomUUID());
            List<Equipment> found = List.of(EquipmentFixture.barbellWithId(foundId));
            given(equipmentRepository.findAllByIdIn(any())).willReturn(found);

            // when & then
            assertThatThrownBy(() -> equipmentReader.readAllByIds(equipmentIds))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }
}
