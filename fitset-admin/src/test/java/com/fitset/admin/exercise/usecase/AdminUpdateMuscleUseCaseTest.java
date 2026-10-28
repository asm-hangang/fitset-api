package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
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
class AdminUpdateMuscleUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks AdminUpdateMuscleUseCase adminUpdateMuscleUseCase;

    private final UUID chestId = UUID.randomUUID();

    @Nested
    class 관리자는_근육을_수정할_수_있다 {

        @Test
        void 이름_설명_회복_반감기를_바꿔_저장한다() {
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(chest));

            adminUpdateMuscleUseCase.execute(new AdminUpdateMuscleUseCase.Input(chestId, "대흉근", "가슴 앞면.", 36));

            verify(muscleCategoryRepository).save(chest);
            assertThat(chest.getName()).isEqualTo("대흉근");
            assertThat(chest.getRecoveryHalfLifeHours()).isEqualTo(36);
        }

        @Test
        void 없는_근육이면_MUSCLE_NOT_FOUND_예외() {
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUpdateMuscleUseCase.execute(
                    new AdminUpdateMuscleUseCase.Input(chestId, "대흉근", "가슴 앞면.", 36)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
        }

        @Test
        void 반감기가_0_이하면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(muscleCategoryRepository.findById(chestId)).willReturn(Optional.of(MuscleCategoryFixture.chestEntity(chestId)));

            assertThatThrownBy(() -> adminUpdateMuscleUseCase.execute(
                    new AdminUpdateMuscleUseCase.Input(chestId, "대흉근", "가슴 앞면.", 0)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(muscleCategoryRepository, never()).save(any());
        }
    }
}
