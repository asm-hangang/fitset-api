package com.fitset.admin.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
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
class AdminUpdateMuscleThumbnailUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @Mock MediaStorage mediaStorage;
    @InjectMocks AdminUpdateMuscleThumbnailUseCase adminUpdateMuscleThumbnailUseCase;

    @Nested
    class 관리자는_근육_썸네일을_교체할_수_있다 {

        @Test
        void muscles_디렉터리에_올려_행에_적고_이전_파일을_지운다() {
            UUID chestId = UUID.randomUUID();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            byte[] image = {1};
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));
            given(mediaStorage.upload("muscles", ImageType.WEBP, image)).willReturn("muscles/new.webp");

            adminUpdateMuscleThumbnailUseCase.execute(
                    new AdminUpdateMuscleThumbnailUseCase.Input(chestId, "image/webp", image));

            assertThat(chest.getThumbnailKey()).isEqualTo("muscles/new.webp");
            verify(muscleCategoryRepository).save(chest);
            verify(mediaStorage).delete("muscles/chest.webp");
        }

        @Test
        void 이미지_형식이_아니면_INVALID_REQUEST_예외이고_올리지_않는다() {
            UUID chestId = UUID.randomUUID();
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(MuscleCategoryFixture.chestEntity(chestId)));

            assertThatThrownBy(() -> adminUpdateMuscleThumbnailUseCase.execute(
                    new AdminUpdateMuscleThumbnailUseCase.Input(chestId, "image/gif", new byte[] {1})))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(mediaStorage, never()).upload(any(), any(), any());
        }
    }
}
