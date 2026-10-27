package com.fitset.admin.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.exercise.usecase.output.AdminMuscleOutput;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGetMusclesUseCaseTest {

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    AdminGetMusclesUseCase adminGetMusclesUseCase;

    @BeforeEach
    void setUp() {
        adminGetMusclesUseCase = new AdminGetMusclesUseCase(muscleCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    class 관리자는_근육_목록을_조회할_수_있다 {

        @Test
        void 근육마다_회복_반감기와_CDN_썸네일이_붙는다() {
            UUID chestId = UUID.randomUUID();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findAll()).willReturn(List.of(chest));

            AdminGetMusclesUseCase.Output output = adminGetMusclesUseCase.execute();

            AdminMuscleOutput item = output.items().getFirst();
            assertThat(item.id()).isEqualTo(chestId);
            assertThat(item.recoveryHalfLifeHours()).isEqualTo(MuscleCategoryFixture.CHEST_HALF_LIFE_HOURS);
            assertThat(item.thumbnailUrl()).isEqualTo(ExerciseFixture.url(chest.getThumbnailKey()));
        }
    }
}
