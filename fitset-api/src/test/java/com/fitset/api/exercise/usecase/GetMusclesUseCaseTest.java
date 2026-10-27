package com.fitset.api.exercise.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.exercise.usecase.output.MuscleOutput;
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
class GetMusclesUseCaseTest {

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    GetMusclesUseCase getMusclesUseCase;

    @BeforeEach
    void setUp() {
        getMusclesUseCase = new GetMusclesUseCase(muscleCategoryRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    class 사용자는_근육_목록을_조회할_수_있다 {

        @Test
        void 근육마다_CDN_주소가_붙은_썸네일로_나온다() {
            UUID chestId = UUID.randomUUID();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(chestId);
            given(muscleCategoryRepository.findAll()).willReturn(List.of(chest));

            GetMusclesUseCase.Output output = getMusclesUseCase.execute();

            assertThat(output.items()).hasSize(1);
            MuscleOutput item = output.items().getFirst();
            assertThat(item.id()).isEqualTo(chestId);
            assertThat(item.name()).isEqualTo(chest.getName());
            assertThat(item.thumbnailUrl()).isEqualTo(ExerciseFixture.url(chest.getThumbnailKey()));
        }

        @Test
        void 근육이_없으면_빈_목록이다() {
            given(muscleCategoryRepository.findAll()).willReturn(List.of());

            assertThat(getMusclesUseCase.execute().items()).isEmpty();
        }
    }
}
