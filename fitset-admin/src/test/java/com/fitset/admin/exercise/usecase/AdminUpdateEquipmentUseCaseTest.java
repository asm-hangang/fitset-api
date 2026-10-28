package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminUpdateEquipmentUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) EquipmentCategoryRepository equipmentCategoryRepository;
    @InjectMocks AdminUpdateEquipmentUseCase adminUpdateEquipmentUseCase;

    private final UUID barbellId = UUID.randomUUID();

    @Nested
    class 관리자는_장비를_수정할_수_있다 {

        @Test
        void 이름과_설명을_바꿔_저장한다() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));

            adminUpdateEquipmentUseCase.execute(new AdminUpdateEquipmentUseCase.Input(barbellId, "올림픽 바벨", "20kg 표준 바."));

            verify(equipmentCategoryRepository).save(barbell);
            assertThat(barbell.getName()).isEqualTo("올림픽 바벨");
            assertThat(barbell.getDescription()).isEqualTo("20kg 표준 바.");
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUpdateEquipmentUseCase.execute(
                    new AdminUpdateEquipmentUseCase.Input(barbellId, "올림픽 바벨", "20kg 표준 바.")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }

        @Test
        void 이름이_비면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            assertThatThrownBy(() -> adminUpdateEquipmentUseCase.execute(
                    new AdminUpdateEquipmentUseCase.Input(barbellId, " ", "20kg 표준 바.")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(equipmentCategoryRepository, never()).save(any());
        }
    }
}
