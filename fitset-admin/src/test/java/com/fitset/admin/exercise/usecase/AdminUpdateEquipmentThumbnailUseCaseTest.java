package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import com.fitset.core.infra.media.MediaStorage;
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
class AdminUpdateEquipmentThumbnailUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) EquipmentCategoryRepository equipmentCategoryRepository;
    @Mock MediaStorage mediaStorage;
    @InjectMocks AdminUpdateEquipmentThumbnailUseCase adminUpdateEquipmentThumbnailUseCase;

    private final UUID barbellId = UUID.randomUUID();
    private final byte[] image = {1, 2, 3};

    @Nested
    class 관리자는_장비_썸네일을_교체할_수_있다 {

        @Test
        void 새_키로_올려_행에_적고_이전_파일을_지운다() {
            EquipmentCategory barbell = EquipmentCategoryFixture.barbellEntity(barbellId);
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.of(barbell));
            given(mediaStorage.upload("equipments", ImageType.PNG, image)).willReturn("equipments/new.png");

            adminUpdateEquipmentThumbnailUseCase.execute(
                    new AdminUpdateEquipmentThumbnailUseCase.Input(barbellId, "image/png", image));

            assertThat(barbell.getThumbnailKey()).isEqualTo("equipments/new.png");
            verify(equipmentCategoryRepository).save(barbell);
            verify(mediaStorage).delete(EquipmentCategoryFixture.BARBELL_THUMBNAIL_KEY);
        }

        @Test
        void 이미지_형식이_아니면_INVALID_REQUEST_예외이고_올리지_않는다() {
            given(equipmentCategoryRepository.findById(barbellId))
                    .willReturn(Optional.of(EquipmentCategoryFixture.barbellEntity(barbellId)));

            assertThatThrownBy(() -> adminUpdateEquipmentThumbnailUseCase.execute(
                    new AdminUpdateEquipmentThumbnailUseCase.Input(barbellId, "image/gif", image)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }

        @Test
        void 없는_장비면_EQUIPMENT_NOT_FOUND_예외() {
            given(equipmentCategoryRepository.findById(barbellId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUpdateEquipmentThumbnailUseCase.execute(
                    new AdminUpdateEquipmentThumbnailUseCase.Input(barbellId, "image/png", image)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }
}
